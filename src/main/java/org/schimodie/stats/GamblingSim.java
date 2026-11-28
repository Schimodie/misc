package org.schimodie.stats;

import java.util.Arrays;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntFunction;
import java.util.random.RandomGenerator;

public class GamblingSim {
    private static final class Stats {
        private static final double[] PERCENTILES = {0.0, 0.01, 0.1, 0.25, 0.5, 0.75, 0.9, 0.99, 1.0};
        private static final String[] PERCENTILE_LABELS =
                {"p000", "p001", "p010", "p025", "p050", "p075", "p090", "p099", "p100"};

        private double[] data = new double[16];
        private int size;

        private double[] percentiles = new double[PERCENTILES.length];
        private double mean;
        private double standardDeviation;
        private double variance;

        void add(double datum) {
            if (size == data.length) {
                data = Arrays.copyOf(data, size * 2);
            }
            data[size++] = datum;
        }

        void compute() {
            double[] sorted = Arrays.copyOf(data, size);
            Arrays.sort(sorted);

            percentiles = Arrays.stream(PERCENTILES)
                    .mapToInt(percentile -> (int) Math.round(percentile * (size - 1)))
                    .mapToDouble(index -> sorted[index])
                    .toArray();

            mean = Arrays.stream(sorted).average().orElse(0.0);
            variance = Arrays.stream(sorted).map(datum -> (datum - mean) * (datum - mean)).sum() / size;
            standardDeviation = Math.sqrt(variance);
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder("""
                    Stats:
                    >>    elements: %d
                    >>        mean: %.2f
                    >>         std: %.2f
                    >>    variance: %.2f
                    >> percentiles:
                    """.formatted(size, mean, standardDeviation, variance));
            for (int i = 0; i < PERCENTILE_LABELS.length; ++i) {
                sb.append("  >> %s: %.2f\n".formatted(PERCENTILE_LABELS[i], percentiles[i]));
            }
            return sb.toString();
        }
    }

    public static void simulate(int numIterations, int numRounds, double startingCapital,
            double minCapitalCap, double maxCapitalCap, double coinHeadProbability,
            DoubleUnaryOperator investmentStrategy) {
        Stats capitalStats = new Stats();
        Stats roundsStats = new Stats();
        RandomGenerator random = RandomGenerator.getDefault();
        double coinThreshold = 1.0 - coinHeadProbability;

        for (int i = 0; i < numIterations; ++i) {
            double capital = startingCapital;
            int round = 1;

            for (; round <= numRounds && capital > minCapitalCap && capital < maxCapitalCap; ++round) {
                double investment = Math.max(0, Math.min(investmentStrategy.applyAsDouble(capital), capital));
                boolean isHeads = random.nextDouble() > coinThreshold;
                capital += isHeads ? investment : -investment;
            }

            capitalStats.add(Math.clamp(capital, minCapitalCap, maxCapitalCap));
            roundsStats.add(round);
        }

        capitalStats.compute();
        roundsStats.compute();

        System.out.print("Capital ");
        System.out.println(capitalStats);
        System.out.print("Round ");
        System.out.println(roundsStats);
    }

    static void main() {
        RandomGenerator random = RandomGenerator.getDefault();
        DoubleUnaryOperator randomStrategy = capital -> random.nextDouble(0.0, capital + 0.00000001);
        IntFunction<DoubleUnaryOperator> percentStrategy = percent -> capital -> percent * capital / 100.0;

        System.out.println("Random:");
        simulate(1_000_000, 100, 25, 0, 250, 0.6, randomStrategy);
        for (int i = 0; i <= 100; i += 5) {
            int percent = i > 0 ? i : 1;
            System.out.println("Percent " + percent + ":");
            simulate(1_000_000, 100, 25, 0, 250, 0.6, percentStrategy.apply(percent));
        }
    }
}
