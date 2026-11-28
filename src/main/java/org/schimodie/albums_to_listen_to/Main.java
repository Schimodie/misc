package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;
import org.schimodie.albums_to_listen_to.config.RunConfig;
import org.schimodie.albums_to_listen_to.database.Storage;
import org.schimodie.albums_to_listen_to.database.StorageFileName;
import org.schimodie.common.data.Tuple2;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public class Main {
    private static final Path DEFAULT_CONFIG_PATH = Path.of("db", "albums-to-listen-to.properties");
    private static final String CONFIG_PROPERTY = "config";

    private static void printAlbums(List<Album> albums, String headerMessage) {
        System.out.println(headerMessage);
        albums.forEach(System.out::println);
    }

    public static void main(String[] args) {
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

        if (Storage.containsFile(filteredAlbumsFileName)) {
            albums = Storage.readAlbums(filteredAlbumsFileName);
            printAlbums(albums, "Fetched already filtered albums: " + albums.size());
        } else {
            AlbumsDownloader albumsDownloader = new AlbumsDownloader("albums", afterDate);

            if (!Storage.containsFile(albumsDownloader.getFileName())) {
                albumsDownloader.downloadAlbums();
            }

            albums = Storage.readAlbums(albumsDownloader.getFileName());
        }

        AlbumsFilter albumsFilter = new AlbumsFilter(albums);
        Tuple2<List<Album>, List<Album>> filteredAlbums = albumsFilter.filter();
        AlbumList goodAlbums = new AlbumList(filteredAlbums.t1())
                .sortBy(Comparator.comparingInt(Album::getVotes))
                .sortByPriority();

        List<Album> highPriorityGoodAlbums = goodAlbums.getHighPriorityAlbums();
        printAlbums(highPriorityGoodAlbums, "Number of high priority good albums: " + highPriorityGoodAlbums.size());

        List<Album> lowPriorityGoodAlbums = goodAlbums.getLowPriorityAlbums();
        printAlbums(lowPriorityGoodAlbums, "\nNumber of low priority good albums: " + lowPriorityGoodAlbums.size());

        printAlbums(filteredAlbums.t2(), "\nNumber of bad albums: " + filteredAlbums.t2().size());

        Storage.writeAlbums(filteredAlbums.t1(), filteredAlbumsFileName);

        if (isDefaultConfig) {
            config.saveStart(config.end());
        }
    }
}
