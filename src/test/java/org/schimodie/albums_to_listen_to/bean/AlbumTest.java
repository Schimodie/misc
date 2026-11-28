package org.schimodie.albums_to_listen_to.bean;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class AlbumTest {
    private static final double DOUBLE_DELTA = 1e-5;

    @ParameterizedTest
    @MethodSource("computeScoreSource")
    void computeScore(double rating, int votes, double expectedScore) {
        Album album = Album.builder().rating(rating).votes(votes).build();
        assertEquals(expectedScore, album.score(), DOUBLE_DELTA);
    }

    private static Stream<Arguments> computeScoreSource() {
        return Stream.of(
                arguments(7.5, 0, 7.5),
                arguments(7.5, 9, 7.5),
                arguments(6.0, 5, 6.0),
                arguments(7.5, 10, 7.583),
                arguments(7.5, 50, 7.81),
                arguments(7.5, 70, 8.0),
                arguments(7.5, 100, 8.074),
                arguments(7.5, 150, 8.19),
                arguments(7.5, 300, 8.409),
                arguments(7.5, 500, 8.487),
                arguments(7.5, 600, 8.487),
                arguments(5.0, 70, 5.5),
                arguments(9.5, 70, 10.0)
        );
    }
}