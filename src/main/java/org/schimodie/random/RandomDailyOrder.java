package org.schimodie.random;

import org.schimodie.common.data.Tuple2;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

public class RandomDailyOrder {
    private static final RandomGenerator RANDOM = RandomGenerator.getDefault();
    private static final List<String> NAMES = List.of("Florin", "Masu", "Mihai", "Oly", "Robert", "Vlad");
    private static final Set<String> NAMES_SET = Set.copyOf(NAMES);
    private static final double[] PROBABILITY_TO_SHUFFLE_AWAY_BY_NPOS = {0.00, 0.05, 0.30, 0.70, 0.95, 1.00};
    private static final Path PREVIOUS_ITERATIONS_FILE_PATH =
            Path.of("/Users/radug/db/random-daily-order/previous-iterations.csv");
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("00.00");

    private RandomDailyOrder() {
    }

    static void main() {
        run();
    }

    public static void analysis() {
        int[] displacementCounts = new int[5];

        for (int numRuns = 1; numRuns <= 100; numRuns *= 10) {
            Arrays.fill(displacementCounts, 0);

            Map<String, int[]> freqs = new HashMap<>();
            for (int i = 0; i < numRuns; ++i) {
                Tuple2<int[], String[]> result = run();

                for (int displacement : result.t1()) {
                    ++displacementCounts[displacement];
                }

                String[] order = result.t2();
                for (int j = 0; j < order.length; ++j) {
                    ++freqs.computeIfAbsent(order[j], _ -> new int[order.length])[j];
                }
            }

            System.out.printf("runs: %3d, ", numRuns);
            for (int i = 0; i < displacementCounts.length; ++i) {
                System.out.printf("%2d: %s, ", i,
                        DECIMAL_FORMAT.format((100.0d * displacementCounts[i]) / (NAMES.size() * numRuns)));
            }
            System.out.println();

            for (Map.Entry<String, int[]> freq : freqs.entrySet()) {
                System.out.printf("%6s: ", freq.getKey());
                for (int i = 0; i < freq.getValue().length; ++i) {
                    System.out.printf("%d: %s, ", i, DECIMAL_FORMAT.format((100.0d * freq.getValue()[i]) / numRuns));
                }
                System.out.println();
            }
        }
    }

    public static Tuple2<int[], String[]> run() {
        String previousIteration = getPreviousIteration();
        String[] shuffle = previousIteration == null
                ? NAMES.toArray(String[]::new)
                : Arrays.stream(previousIteration.split(",")).filter(NAMES_SET::contains).toArray(String[]::new);

        BitSet hasBeenUsed = new BitSet(shuffle.length);
        String[] newShuffle = new String[shuffle.length];
        int[] actualDisplacement = new int[shuffle.length];
        for (int position = 0; position < shuffle.length; ++position) {
            boolean hasBeenSet = false;
            while (!hasBeenSet) {
                int displacement = 0;
                double displacementProb = RANDOM.nextDouble();

                for (int j = 1; j < PROBABILITY_TO_SHUFFLE_AWAY_BY_NPOS.length; ++j) {
                    if (PROBABILITY_TO_SHUFFLE_AWAY_BY_NPOS[j - 1] <= displacementProb
                            && displacementProb <= PROBABILITY_TO_SHUFFLE_AWAY_BY_NPOS[j]) {
                        displacement = j - 1;
                        break;
                    }
                }

                int offset = RANDOM.nextBoolean() ? displacement : -displacement;
                int newPosition = (shuffle.length + position + offset) % shuffle.length;

                if (!hasBeenUsed.get(newPosition)) {
                    hasBeenSet = true;
                    newShuffle[newPosition] = shuffle[position];
                    actualDisplacement[position] = displacement;

                    hasBeenUsed.set(newPosition);
                }
            }
        }

        System.out.println(Arrays.toString(newShuffle));
        writeNextIteration(newShuffle);
        return Tuple2.of(actualDisplacement, newShuffle);
    }

    private static String getPreviousIteration() {
        try {
            List<String> lines = Files.readAllLines(createPreviousIterationsFile(), StandardCharsets.UTF_8);
            return lines.isEmpty() ? null : lines.getLast();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void writeNextIteration(String[] nextIteration) {
        try {
            Files.writeString(createPreviousIterationsFile(), String.join(",", nextIteration) + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Path createPreviousIterationsFile() throws IOException {
        if (Files.notExists(PREVIOUS_ITERATIONS_FILE_PATH)) {
            Files.createDirectories(PREVIOUS_ITERATIONS_FILE_PATH.getParent());
            Files.createFile(PREVIOUS_ITERATIONS_FILE_PATH);
        }
        return PREVIOUS_ITERATIONS_FILE_PATH;
    }
}
