package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public record AlbumsPage(String title, String notice, List<Section> sections) {
    public record Section(String heading, List<Album> albums) {
    }

    private static final Pattern ARTIST_SUFFIX = Pattern.compile("(\\s*\\([^()]*\\))+$");
    private static final Pattern ALBUM_SUFFIX = Pattern.compile("(\\s*\\[[^\\[\\]]*\\])+$");

    private static final String PAGE_TEMPLATE = """
            <!doctype html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>%1$s</title>
            <style>
            :root {
              color-scheme: light dark;
              --bg: #f6f7f9;
              --surface: #ffffff;
              --text: #1c1f24;
              --muted: #667085;
              --border: #e3e6eb;
              --stripe: #f9fafb;
              --hover: #eef2ff;
              --icon: #98a2b3;
              --icon-hover: #1c1f24;
              --done: #12b76a;
              --negative: #b42318;
              --positive: #067647;
              --notice-bg: #fffaeb;
              --notice-border: #f79009;
            }
            @media (prefers-color-scheme: dark) {
              :root {
                --bg: #0f1115;
                --surface: #171a21;
                --text: #e6e8ec;
                --muted: #98a2b3;
                --border: #2a2f3a;
                --stripe: #1b1f27;
                --hover: #232a3d;
                --icon: #667085;
                --icon-hover: #e6e8ec;
                --done: #32d583;
                --negative: #f97066;
                --positive: #6ce9a6;
                --notice-bg: #2a2110;
                --notice-border: #fdb022;
              }
            }
            * { box-sizing: border-box; }
            body {
              margin: 0;
              padding: 32px 16px 64px;
              background: var(--bg);
              color: var(--text);
              font: 14px/1.45 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
            }
            main { max-width: 1280px; margin: 0 auto; }
            h1 { font-size: 22px; margin: 0 0 24px; }
            h2 { font-size: 16px; margin: 32px 0 12px; display: flex; gap: 8px; align-items: baseline; }
            h2 .count { color: var(--muted); font-weight: 500; }
            .table-wrap {
              overflow-x: auto;
              background: var(--surface);
              border: 1px solid var(--border);
              border-radius: 10px;
            }
            table { width: 100%%; border-collapse: collapse; }
            th, td {
              padding: 8px 12px;
              text-align: left;
              vertical-align: middle;
              border-bottom: 1px solid var(--border);
              white-space: nowrap;
            }
            th { position: sticky; top: 0; background: var(--surface); color: var(--muted); font-weight: 600; font-size: 12px; text-transform: uppercase; letter-spacing: .04em; }
            tbody tr:nth-child(even) { background: var(--stripe); }
            tbody tr:hover { background: var(--hover); }
            tbody tr:last-child td { border-bottom: none; }
            .num { font-variant-numeric: tabular-nums; }
            td.score { font-weight: 700; }
            td.delta.neg { color: var(--negative); }
            td.delta.pos { color: var(--positive); }
            td.album { font-weight: 600; }
            td.genres { color: var(--muted); }
            .stack { display: flex; flex-direction: column; align-items: flex-start; gap: 2px; }
            .item { display: inline-flex; align-items: center; gap: 4px; }
            .empty { padding: 16px; color: var(--muted); }
            .notice {
              margin: -8px 0 24px;
              padding: 10px 14px;
              background: var(--notice-bg);
              border-left: 4px solid var(--notice-border);
              border-radius: 6px;
            }
            button.copy {
              display: inline-flex;
              align-items: center;
              justify-content: center;
              width: 22px;
              height: 22px;
              padding: 0;
              border: none;
              border-radius: 5px;
              background: transparent;
              color: var(--icon);
              cursor: pointer;
            }
            button.copy:hover { color: var(--icon-hover); background: var(--border); }
            button.copy svg { width: 14px; height: 14px; }
            button.copy .check { display: none; }
            button.copy.done { color: var(--done); }
            button.copy.done .clip { display: none; }
            button.copy.done .check { display: block; }
            </style>
            </head>
            <body>
            <main>
            <h1>%1$s</h1>
            %2$s
            %3$s
            </main>
            <script>
            document.addEventListener("click", async event => {
              const button = event.target.closest("button.copy");
              if (!button) {
                return;
              }
              const text = button.dataset.copy;
              try {
                await navigator.clipboard.writeText(text);
              } catch (error) {
                const area = document.createElement("textarea");
                area.value = text;
                document.body.append(area);
                area.select();
                document.execCommand("copy");
                area.remove();
              }
              button.classList.add("done");
            });
            </script>
            </body>
            </html>
            """;

    private static final String SECTION_TEMPLATE = """
            <section>
            <h2>%s <span class="count">%d</span></h2>
            <div class="table-wrap">
            %s
            </div>
            </section>
            """;

    private static final String TABLE_TEMPLATE = """
            <table>
            <thead><tr><th>Score</th><th>Δ</th><th>Artist</th><th>Album</th><th>Rating</th><th>Votes</th><th>Genres</th></tr></thead>
            <tbody>
            %s
            </tbody>
            </table>""";

    private static final String ROW_TEMPLATE = """
            <tr><td class="num score">%s</td><td class="num delta%s">%s</td><td>%s</td><td class="album">%s</td>\
            <td class="num">%s</td><td class="num">%d</td><td class="genres">%s</td></tr>""";

    private static final String STACK_TEMPLATE = "<div class=\"stack\">%s</div>";
    private static final String ITEM_TEMPLATE = "<span class=\"item\">%s</span>";
    private static final String COPY_ITEM_TEMPLATE = """
            <span class="item">%s<button class="copy" title="Copy %s" data-copy="%s">\
            <svg class="clip" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">\
            <rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15H4a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v1"/></svg>\
            <svg class="check" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">\
            <path d="M20 6 9 17l-5-5"/></svg></button></span>""";

    private static final String EMPTY_SECTION = "<div class=\"empty\">No albums</div>";
    private static final String NOTICE_TEMPLATE = "<p class=\"notice\">%s</p>";

    public String toHtml() {
        String body = sections.stream()
                .map(AlbumsPage::renderSection)
                .collect(Collectors.joining("\n"));
        String noticeHtml = notice == null ? "" : NOTICE_TEMPLATE.formatted(escape(notice));
        return PAGE_TEMPLATE.formatted(escape(title), noticeHtml, body);
    }

    private static String renderSection(Section section) {
        String content = section.albums().isEmpty() ? EMPTY_SECTION : renderTable(section.albums());
        return SECTION_TEMPLATE.formatted(escape(section.heading()), section.albums().size(), content);
    }

    private static String renderTable(List<Album> albums) {
        String rows = IntStream.range(0, albums.size())
                .mapToObj(i -> renderRow(albums.get(i), i == 0 ? null : albums.get(i - 1)))
                .collect(Collectors.joining("\n"));
        return TABLE_TEMPLATE.formatted(rows);
    }

    private static String renderRow(Album album, Album previous) {
        double delta = previous == null ? 0.0 : album.score() - previous.score();
        String deltaClass = previous == null || Math.abs(delta) < 0.0005 ? "" : delta < 0 ? " neg" : " pos";
        String deltaText = previous == null ? "" : String.format(Locale.ROOT, "%+.3f", delta);

        String artists = stack(album.artists().stream()
                .map(artist -> copyItem(artist, spotifyFilter("artist", ARTIST_SUFFIX, artist)))
                .toList());
        String albumName = copyItem(album.album(), spotifyFilter("album", ALBUM_SUFFIX, album.album()));
        String genres = stack(album.genres().stream()
                .map(genre -> ITEM_TEMPLATE.formatted(escape(genre)))
                .toList());

        return ROW_TEMPLATE.formatted(
                String.format(Locale.ROOT, "%.3f", album.score()),
                deltaClass,
                deltaText,
                artists,
                albumName,
                String.format(Locale.ROOT, "%.1f", album.rating()),
                album.votes(),
                genres);
    }

    private static String stack(List<String> items) {
        return STACK_TEMPLATE.formatted(String.join("", items));
    }

    private static String copyItem(String label, String copyText) {
        return COPY_ITEM_TEMPLATE.formatted(escape(label), escape(copyText), escape(copyText));
    }

    private static String spotifyFilter(String field, Pattern suffix, String value) {
        return "%s:\"%s\"".formatted(field, suffix.matcher(value).replaceAll("").trim());
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
