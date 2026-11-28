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
    private static final Path ROOT_DIR =
            Path.of("/home/schimodie/Code/Java/misc/db/metalstorm-lastfm-spotify-playlist");

    private Storage() {
    }

    public static boolean containsFile(StorageFolder folder, String fileName) {
        return Files.exists(resolve(folder, fileName));
    }

    public static List<Album> readAlbums(StorageFolder folder, String fileName) {
        Path albumsFile = resolve(folder, fileName);
        if (!Files.exists(albumsFile)) {
            throw new RuntimeException("File '%s' does not exist".formatted(albumsFile.toAbsolutePath()));
        }

        try (Stream<String> lines = Files.lines(albumsFile, StandardCharsets.UTF_8)) {
            return lines.map(Album::from).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void writeAlbums(List<Album> albums, StorageFolder folder, String fileName) {
        write(resolve(folder, fileName), albums.stream().map(Album::toString).toList());
    }

    public static Path writeText(String text, StorageFolder folder, String fileName) {
        Path file = resolve(folder, fileName);
        write(file, List.of(text));
        return file;
    }

    private static void write(Path file, List<String> lines) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write file '%s'".formatted(file.toAbsolutePath()), e);
        }
    }

    private static Path resolve(StorageFolder folder, String fileName) {
        return ROOT_DIR.resolve(folder.directoryName()).resolve(fileName);
    }
}
