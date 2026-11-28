package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;
import org.schimodie.albums_to_listen_to.client.MetalstormClient;
import org.schimodie.albums_to_listen_to.database.Storage;
import org.schimodie.albums_to_listen_to.database.StorageFileName;
import org.schimodie.albums_to_listen_to.database.StorageFolder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class AlbumsDownloader {
    private final String fileName;
    private final Instant afterDate;

    public AlbumsDownloader(String fileNamePrefix, Instant afterDate) {
        this.afterDate = Objects.requireNonNull(afterDate);
        this.fileName = StorageFileName.createFileName(Objects.requireNonNull(fileNamePrefix), afterDate);
    }

    public String getFileName() {
        return fileName;
    }

    public void downloadAlbums() {
        try (MetalstormClient msClient = new MetalstormClient()) {
            int page = 1;
            List<Album> albums = new ArrayList<>();

            do {
                albums.addAll(msClient.getAlbums(page++));
            } while (!msClient.isLastPage() && !albums.getLast().date().isBefore(afterDate));

            Storage.writeAlbums(albums, StorageFolder.ALBUMS, fileName);
        }
    }
}
