package org.schimodie.albums_to_listen_to.database;

import org.schimodie.albums_to_listen_to.bean.Album;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class Storage {
    private static final Path ALBUMS_SERDE_DIR =
            Path.of("/home/schimodie/Code/Java/misc/db/metalstorm-lastfm-spotify-playlist");

    private Storage() {
    }

    public static boolean containsFile(String fileName) {
        return Files.exists(resolve(fileName));
    }

    public static List<Album> readAlbums(String fileName) {
        Path albumsFile = resolve(fileName);
        if (!Files.exists(albumsFile)) {
            throw new RuntimeException("File '%s' does not exist".formatted(albumsFile.toAbsolutePath()));
        }

        try (Stream<String> lines = Files.lines(albumsFile, StandardCharsets.UTF_8)) {
            return lines.map(Album::from).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void writeAlbums(List<Album> albums, String fileName) {
        Path albumsFile = resolve(fileName);

        try {
            Files.createDirectories(albumsFile.getParent());
            Files.write(albumsFile, albums.stream().map(Album::toString).toList(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write file '%s'".formatted(albumsFile.toAbsolutePath()), e);
        }
    }

    private static Path resolve(String fileName) {
        return ALBUMS_SERDE_DIR.resolve(fileName);
    }
}
