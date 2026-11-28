package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;
import org.schimodie.albums_to_listen_to.client.LastFMClient;
import org.schimodie.common.data.Tuple2;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class AlbumsFilter {
    private static final double EPSILON = 0.0000001d;
    private static final Duration LAST_FM_DELAY = Duration.ofMillis(200);

    private final LastFMClient lastFMClient;
    private final List<Album> problemAlbums;
    private final List<Album> albums;

    private int processedAlbums;

    public AlbumsFilter(List<Album> albums) {
        this.lastFMClient = new LastFMClient();
        this.problemAlbums = new ArrayList<>();
        this.albums = albums;
    }

    public Tuple2<List<Album>, List<Album>> filter() {
        problemAlbums.clear();
        List<Album> filteredList = albums.stream()
                .filter(album -> !album.genres().contains("grind")
                        && (album.type().equalsIgnoreCase("studio") || album.type().equalsIgnoreCase("ep")))
                .filter(AlbumsFilter::filterByRatingAndVotes)
                .filter(this::filterByNoListensOnLastFM)
                .toList();
        return Tuple2.of(filteredList, problemAlbums);
    }

    private boolean filterByNoListensOnLastFM(Album album) {
        JsonNode albumInfo = lastFMClient.getAlbumInfo(album.artists().getFirst(), album.album());
        JsonNode userPlayCount = albumInfo == null ? null : albumInfo.path("album").path("userplaycount");

        if (++processedAlbums % 10 == 0) {
            System.out.println("Processed albums: " + processedAlbums);
        }

        if (userPlayCount == null || userPlayCount.isMissingNode() || userPlayCount.isNull()) {
            problemAlbums.add(album);
            return false;
        }

        try {
            Thread.sleep(LAST_FM_DELAY);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        return userPlayCount.asInt(1) == 0;
    }

    private static boolean filterByRatingAndVotes(Album album) {
        double rating = album.rating();
        int votes = album.votes();

        return (rating >= 7.8 && votes >= 10)
                || (Math.abs(rating - 7.7) <= EPSILON && votes >= 12)
                || (Math.abs(rating - 7.6) <= EPSILON && votes >= 13)
                || (Math.abs(rating - 7.5) <= EPSILON && votes >= 15)
                || (Math.abs(rating - 7.4) <= EPSILON && votes >= 17)
                || (7.2 <= rating && rating <= 7.3 && votes >= 20)
                || (Math.abs(rating - 7.1) <= EPSILON && votes >= 23)
                || (Math.abs(rating - 7.0) <= EPSILON && votes >= 25);
    }
}
