package org.schimodie.albums_to_listen_to.client;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitUntilState;

import org.schimodie.albums_to_listen_to.bean.Album;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;

public class MetalstormClient implements AutoCloseable {
    private static final String ROOT_URL = "https://metalstorm.net";
    private static final Path PROFILE_DIR = Path.of("db", "browser-profile");
    private static final Path CHROMIUM_PATH = Path.of("/usr/bin/chromium");
    private static final String ENABLE_AUTOMATION_ARG = "--enable-automation";
    private static final String DISABLE_AUTOMATION_CONTROLLED_ARG = "--disable-blink-features=AutomationControlled";
    private static final String ALBUM_ROWS_SELECTOR = "#page-content .cbox.mb-4 table.table-striped > tbody > tr";
    private static final String NEXT_PAGE_LINK_SELECTOR = "ul.ms-pagination li.page-item.active ~ li.page-item a.page-link";
    private static final String CHALLENGE_TITLE_PREFIX = "Just a moment";
    private static final String CHALLENGE_FRAME_HOST = "challenges.cloudflare.com";
    private static final String TODAY = "Today";

    private static final Duration CHECK_INTERVAL = Duration.ofSeconds(1);
    private static final Duration PAGE_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration UNKNOWN_PAGE_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration CHALLENGE_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration MIN_PAGE_DELAY = Duration.ofSeconds(5);
    private static final Duration MAX_PAGE_DELAY = Duration.ofSeconds(10);

    private static final RandomGenerator RANDOM = RandomGenerator.getDefault();
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);

    private enum PageState { ALBUMS, CHALLENGE, UNKNOWN }

    private final Playwright playwright;
    private final BrowserContext context;
    private final Page page;
    private boolean hasNavigated = false;
    private boolean lastPage = false;

    public MetalstormClient() {
        Path profileDir = PROFILE_DIR.toAbsolutePath();
        try {
            Files.createDirectories(profileDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not create browser profile dir '%s'".formatted(profileDir), e);
        }

        this.playwright = Playwright.create();
        this.context = playwright.chromium().launchPersistentContext(profileDir,
                new BrowserType.LaunchPersistentContextOptions()
                        .setExecutablePath(CHROMIUM_PATH)
                        .setHeadless(false)
                        .setViewportSize(null)
                        .setIgnoreDefaultArgs(List.of(ENABLE_AUTOMATION_ARG))
                        .setArgs(List.of(DISABLE_AUTOMATION_CONTROLLED_ARG)));
        this.page = context.pages().isEmpty() ? context.newPage() : context.pages().getFirst();
    }

    private static Album createAlbum(ElementHandle albumRow) {
        ElementHandle contentCell = albumRow.querySelector("td.w-100");
        List<ElementHandle> artistLinks = contentCell.querySelectorAll("a[href*='band_id']");
        ElementHandle albumLink = contentCell.querySelector("a[href*='album_id']");
        ElementHandle ratingCol = contentCell.querySelector("[data-bs-title]");
        ElementHandle typeSpan = contentCell.querySelector(".col-lg-2 span.dark:not(.d-md-none)");
        ElementHandle genreCol = contentCell.querySelector(".col-lg-3");

        return Album.builder()
                .artists(artistLinks.stream()
                        .map(ElementHandle::innerText)
                        .toList())
                .artistIds(artistLinks.stream()
                        .map(anchor -> anchor.getAttribute("href").split("=")[1])
                        .toList())
                .album(albumLink.innerText())
                .albumId(albumLink.getAttribute("href").split("=")[1])
                .date(parseDate(albumLink.getAttribute("data-content-2")))
                .type(typeSpan != null
                        ? typeSpan.innerText().replaceAll("[\\[\\]]", "").trim()
                        : "Studio")
                .genres(genreCol != null
                        ? Arrays.stream(genreCol.innerText().split(","))
                                .map(String::trim)
                                .filter(s -> !s.isEmpty())
                                .toList()
                        : List.of())
                .rating(Optional.ofNullable(ratingCol)
                        .map(col -> col.querySelector("span.bold"))
                        .map(ElementHandle::innerText)
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(Double::parseDouble)
                        .orElse(0.0))
                .votes(Optional.ofNullable(ratingCol)
                        .map(col -> col.getAttribute("data-bs-title"))
                        .map(tooltip -> tooltip.replaceAll("[^0-9]", ""))
                        .filter(s -> !s.isEmpty())
                        .map(Integer::parseInt)
                        .orElse(0))
                .build();
    }

    private static Instant parseDate(String releaseInfo) {
        String text = releaseInfo.split("\u2800")[0];
        String datePart = text.substring(text.indexOf(':') + 1).trim();
        LocalDate date = datePart.equals(TODAY)
                ? LocalDate.now(ZoneOffset.UTC)
                : LocalDate.parse(datePart, DATE_FORMATTER);
        return date.atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private static Duration randomPageDelay() {
        return Duration.ofMillis(RANDOM.nextLong(MIN_PAGE_DELAY.toMillis(), MAX_PAGE_DELAY.toMillis() + 1));
    }

    public boolean isLastPage() {
        return lastPage;
    }

    public List<Album> getAlbums(int pageNumber) {
        try {
            if (hasNavigated) {
                Thread.sleep(randomPageDelay());
            }
            hasNavigated = true;

            page.navigate("%s/events/new_releases.php?page=%d".formatted(ROOT_URL, pageNumber),
                    new Page.NavigateOptions().setWaitUntil(WaitUntilState.LOAD));
            waitForAlbums(pageNumber);
            lastPage = page.querySelector(NEXT_PAGE_LINK_SELECTOR) == null;

            List<Album> albums = page.querySelectorAll(ALBUM_ROWS_SELECTOR).stream()
                    .map(MetalstormClient::createAlbum)
                    .toList();

            System.out.printf("Fetched %d albums from page %d of MetalStorm%n", albums.size(), pageNumber);
            return albums;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private void waitForAlbums(int pageNumber) throws InterruptedException {
        Instant deadline = Instant.now().plus(PAGE_TIMEOUT);
        Instant unknownSince = null;
        Instant challengeDeadline = null;

        while (Instant.now().isBefore(deadline)) {
            switch (pageState()) {
                case ALBUMS -> {
                    page.waitForLoadState(LoadState.LOAD);
                    return;
                }
                case CHALLENGE -> {
                    unknownSince = null;
                    
                    if (challengeDeadline == null) {
                        challengeDeadline = Instant.now().plus(CHALLENGE_TIMEOUT);
                        System.out.printf("Cloudflare challenge on page %d of MetalStorm, solve it in the browser window within %d seconds%n",
                                pageNumber, CHALLENGE_TIMEOUT.toSeconds());
                    } else if (Instant.now().isAfter(challengeDeadline)) {
                        throw new RuntimeException("Cloudflare challenge on page %d of MetalStorm did not pass within %d seconds: %s"
                                .formatted(pageNumber, CHALLENGE_TIMEOUT.toSeconds(), describePage()));
                    }
                }
                case UNKNOWN -> {
                    if (unknownSince == null) {
                        unknownSince = Instant.now();
                    } else if (Instant.now().isAfter(unknownSince.plus(UNKNOWN_PAGE_TIMEOUT))) {
                        throw new RuntimeException("Page %d of MetalStorm shows neither albums nor a Cloudflare challenge: %s"
                                .formatted(pageNumber, describePage()));
                    }
                }
            }

            Thread.sleep(CHECK_INTERVAL);
        }

        throw new RuntimeException("Page %d of MetalStorm did not show albums within %d minutes: %s"
                .formatted(pageNumber, PAGE_TIMEOUT.toMinutes(), describePage()));
    }

    private PageState pageState() {
        try {
            if (!page.querySelectorAll(ALBUM_ROWS_SELECTOR).isEmpty()) {
                return PageState.ALBUMS;
            }

            boolean isChallenge = page.title().startsWith(CHALLENGE_TITLE_PREFIX)
                    || page.frames().stream().anyMatch(frame -> frame.url().contains(CHALLENGE_FRAME_HOST));
            return isChallenge ? PageState.CHALLENGE : PageState.UNKNOWN;
        } catch (PlaywrightException e) {
            return PageState.UNKNOWN;
        }
    }

    private String describePage() {
        try {
            return "url '%s', title '%s'".formatted(page.url(), page.title());
        } catch (PlaywrightException e) {
            return "url '%s'".formatted(page.url());
        }
    }

    @Override
    public void close() {
        context.close();
        playwright.close();
    }
}
