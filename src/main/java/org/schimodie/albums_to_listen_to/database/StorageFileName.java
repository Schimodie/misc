package org.schimodie.albums_to_listen_to.database;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Arrays;
import java.util.stream.Collectors;

public class StorageFileName {
    public static final DateTimeFormatter DT_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd")
            .parseDefaulting(ChronoField.NANO_OF_DAY, 0)
            .toFormatter()
            .withZone(ZoneOffset.UTC);

    private static final String FILE_PART_SEPARATOR = "-";
    private static final String JSON_EXTENSION = ".json";
    private static final String HTML_EXTENSION = ".html";

    private StorageFileName() {
    }

    public static String createFileName(Object... fileParts) {
        return join(JSON_EXTENSION, fileParts);
    }

    public static String createHtmlFileName(Object... fileParts) {
        return join(HTML_EXTENSION, fileParts);
    }

    private static String join(String extension, Object... fileParts) {
        return Arrays.stream(fileParts)
                .map(StorageFileName::cast)
                .collect(Collectors.joining(FILE_PART_SEPARATOR, "", extension));
    }

    private static String cast(Object object) {
        return switch (object) {
            case null -> "null";
            case String string -> string;
            case Instant instant -> DT_FORMATTER.format(instant);
            default -> object.toString();
        };
    }
}
