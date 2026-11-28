package org.schimodie.albums_to_listen_to;

import org.schimodie.albums_to_listen_to.bean.Album;
import org.schimodie.albums_to_listen_to.client.LastFMClient;
import org.schimodie.common.data.Tuple2;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class AlbumsFilter {
    private static final double epsilon = 0.0000001d;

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
        JsonNode albumInfo = lastFMClient.getAlbumInfo(album.artists().get(0), album.album());
        JsonNode albumNode = albumInfo == null || albumInfo.isNull() || albumInfo.isMissingNode()
                ? null
                : albumInfo.get("album");
        JsonNode userPlayCount = albumNode == null || albumNode.isNull() || albumNode.isMissingNode()
                ? null
                : albumNode.get("userplaycount");

        ++processedAlbums;
        if (processedAlbums % 10 == 0) {
            System.out.println("Processed albums: " + processedAlbums);
        }

        if (userPlayCount == null || userPlayCount.isMissingNode() || userPlayCount.isNull()) {
            problemAlbums.add(album);
            return false;
        }

        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        return userPlayCount.asInt(1) == 0;
    }

    private static boolean filterByRatingAndVotes(Album album) {
        return (album.rating() >= 7.8 && album.votes() >= 10)
                || (Math.abs(album.rating() - 7.7) <= epsilon && album.votes() >= 12)
                || (Math.abs(album.rating() - 7.6) <= epsilon && album.votes() >= 13)
                || (Math.abs(album.rating() - 7.5) <= epsilon && album.votes() >= 15)
                || (Math.abs(album.rating() - 7.4) <= epsilon && album.votes() >= 17)
                || (7.2 <= album.rating() && album.rating() <= 7.3 && album.votes() >= 20)
                || (Math.abs(album.rating() - 7.1) <= epsilon && album.votes() >= 23)
                || (Math.abs(album.rating() - 7.0) <= epsilon && album.votes() >= 25);
    }
}
