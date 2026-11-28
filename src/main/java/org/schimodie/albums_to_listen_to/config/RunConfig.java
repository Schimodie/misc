package org.schimodie.albums_to_listen_to.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.regex.Pattern;

import static org.schimodie.albums_to_listen_to.database.StorageFileName.DT_FORMATTER;

public record RunConfig(Path path, Instant start, Instant end, int bufferDays) {
    public static final String START_KEY = "start";
    public static final String END_KEY = "end";
    public static final String BUFFER_DAYS_KEY = "buffer.days";
    public static final int DEFAULT_BUFFER_DAYS = 14;

    private static final Pattern START_LINE_PATTERN = Pattern.compile("^\\s*" + Pattern.quote(START_KEY) + "\\s*[=:]");
    private static final String USAGE = String.format(
            "%s=yyyy-MM-dd (required), %s=yyyy-MM-dd (optional, defaults to today), %s=N (optional, defaults to %d)",
            START_KEY, END_KEY, BUFFER_DAYS_KEY, DEFAULT_BUFFER_DAYS);

    public static RunConfig load(Path path) {
        if (!Files.isRegularFile(path)) {
            throw new RuntimeException(String.format(
                    "Config file '%s' does not exist. Expected keys: %s", path.toAbsolutePath(), USAGE));
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new RuntimeException(String.format("Could not read config file '%s'", path.toAbsolutePath()), e);
        }

        String start = valueOf(properties, START_KEY);
        if (start == null) {
            throw new RuntimeException(String.format(
                    "Config file '%s' has no '%s'. Expected keys: %s", path.toAbsolutePath(), START_KEY, USAGE));
        }

        String end = valueOf(properties, END_KEY);
        String bufferDays = valueOf(properties, BUFFER_DAYS_KEY);

        return new RunConfig(
                path,
                parseDate(path, START_KEY, start),
                end == null ? Instant.now().truncatedTo(ChronoUnit.DAYS) : parseDate(path, END_KEY, end),
                bufferDays == null ? DEFAULT_BUFFER_DAYS : parseInt(path, BUFFER_DAYS_KEY, bufferDays));
    }

    public Instant afterDate() {
        return start.minus(bufferDays, ChronoUnit.DAYS);
    }

    public void saveStart(Instant newStart) {
        String startLine = START_KEY + "=" + DT_FORMATTER.format(newStart);

        try {
            List<String> lines = new ArrayList<>();
            boolean replaced = false;

            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (START_LINE_PATTERN.matcher(line).find()) {
                    lines.add(startLine);
                    replaced = true;
                } else {
                    lines.add(line);
                }
            }

            if (!replaced) {
                lines.add(startLine);
            }

            Files.write(path, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(String.format("Could not update config file '%s'", path.toAbsolutePath()), e);
        }
    }

    private static String valueOf(Properties properties, String key) {
        String value = properties.getProperty(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Instant parseDate(Path path, String key, String value) {
        try {
            return Instant.from(DT_FORMATTER.parse(value));
        } catch (DateTimeParseException e) {
            throw new RuntimeException(String.format(
                    "Config file '%s' has an invalid '%s': '%s'. Expected yyyy-MM-dd", path.toAbsolutePath(), key, value),
                    e);
        }
    }

    private static int parseInt(Path path, String key, String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new RuntimeException(String.format(
                    "Config file '%s' has an invalid '%s': '%s'. Expected a whole number", path.toAbsolutePath(), key,
                    value), e);
        }
    }
}
