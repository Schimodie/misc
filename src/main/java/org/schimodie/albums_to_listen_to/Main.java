package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;
import org.schimodie.albums_to_listen_to.config.RunConfig;
import org.schimodie.albums_to_listen_to.database.Storage;
import org.schimodie.albums_to_listen_to.database.StorageFileName;
import org.schimodie.albums_to_listen_to.database.StorageFolder;
import org.schimodie.common.data.Tuple2;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import static org.schimodie.albums_to_listen_to.database.StorageFileName.DT_FORMATTER;

public class Main {
    private static final Path DEFAULT_CONFIG_PATH = Path.of("db", "albums-to-listen-to.properties");
    private static final String CONFIG_PROPERTY = "config";
    private static final String OPEN_COMMAND = "xdg-open";

    private static void printAlbums(List<Album> albums, String headerMessage) {
        System.out.println(headerMessage);
        albums.forEach(System.out::println);
    }

    private static List<Album> sortByVotesThenScore(List<Album> albums) {
        return new AlbumList(albums)
                .sortBy(Comparator.comparingInt(Album::votes))
                .sortByPriority()
                .albums();
    }

    private static Path writeAlbumsPage(Instant afterDate, Instant today, List<AlbumsPage.Section> sections) {
        String title = "Albums to listen to, %s to %s".formatted(DT_FORMATTER.format(afterDate), DT_FORMATTER.format(today));
        return Storage.writeText(new AlbumsPage(title, sections).toHtml(), StorageFolder.HTML,
                StorageFileName.createHtmlFileName("albums", afterDate, "to", today));
    }

    private static void open(Path file) {
        try {
            new ProcessBuilder(OPEN_COMMAND, file.toString())
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
        } catch (IOException e) {
            System.out.printf("Could not open '%s' with %s: %s%n", file, OPEN_COMMAND, e.getMessage());
        }
    }

    static void main() {
        String configProperty = System.getProperty(CONFIG_PROPERTY);
        Path configPath = configProperty == null || configProperty.isBlank()
                ? DEFAULT_CONFIG_PATH
                : Path.of(configProperty);
        boolean isDefaultConfig = configPath.toAbsolutePath().normalize()
                .equals(DEFAULT_CONFIG_PATH.toAbsolutePath().normalize());
        RunConfig config = RunConfig.load(configPath);

        Instant afterDate = config.afterDate();
        Instant today = config.end();
        String filteredAlbumsFileName = StorageFileName.createFileName(
                "filtered-albums-on", today, "from", afterDate);
        List<Album> albums;

        if (Storage.containsFile(StorageFolder.FILTERED_ALBUMS, filteredAlbumsFileName)) {
            albums = Storage.readAlbums(StorageFolder.FILTERED_ALBUMS, filteredAlbumsFileName);
            printAlbums(albums, "Fetched already filtered albums: " + albums.size());
        } else {
            AlbumsDownloader albumsDownloader = new AlbumsDownloader("albums", afterDate);

            if (!Storage.containsFile(StorageFolder.ALBUMS, albumsDownloader.getFileName())) {
                albumsDownloader.downloadAlbums();
            }

            albums = Storage.readAlbums(StorageFolder.ALBUMS, albumsDownloader.getFileName());
        }

        AlbumsFilter albumsFilter = new AlbumsFilter(albums);
        Tuple2<List<Album>, List<Album>> filteredAlbums = albumsFilter.filter();
        AlbumList goodAlbums = new AlbumList(sortByVotesThenScore(filteredAlbums.t1()));

        List<Album> highPriorityGoodAlbums = goodAlbums.getHighPriorityAlbums().reversed();
        printAlbums(highPriorityGoodAlbums, "Number of high priority good albums: " + highPriorityGoodAlbums.size());

        List<Album> lowPriorityGoodAlbums = goodAlbums.getLowPriorityAlbums();
        printAlbums(lowPriorityGoodAlbums, "\nNumber of low priority good albums: " + lowPriorityGoodAlbums.size());

        List<Album> badAlbums = sortByVotesThenScore(filteredAlbums.t2()).reversed();
        printAlbums(badAlbums, "\nNumber of bad albums: " + badAlbums.size());

        Storage.writeAlbums(filteredAlbums.t1(), StorageFolder.FILTERED_ALBUMS, filteredAlbumsFileName);

        Path albumsPage = writeAlbumsPage(afterDate, today, List.of(
                new AlbumsPage.Section("High priority", highPriorityGoodAlbums),
                new AlbumsPage.Section("Low priority", lowPriorityGoodAlbums),
                new AlbumsPage.Section("Bad albums", badAlbums)));
        System.out.println("\nAlbum tables: " + albumsPage);
        open(albumsPage);

        if (isDefaultConfig) {
            config.saveStart(config.end());
        }
    }
}
