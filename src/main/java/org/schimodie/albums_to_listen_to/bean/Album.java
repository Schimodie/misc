package org.schimodie.albums_to_listen_to.bean;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

@JsonPropertyOrder({"score", "rating", "votes", "artists", "album", "artistIds", "albumId", "genres", "type", "date"})
public record Album(
        double score,
        double rating,
        @JsonAlias("numVotes") int votes,
        List<String> artists,
        String album,
        List<String> artistIds,
        String albumId,
        @JsonAlias("genre") @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY) List<String> genres,
        String type,
        Instant date) {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    private static final int SIGMOID_MIDPOINT = 70;
    private static final double LEFT_STEEPNESS = 0.04;
    private static final double RIGHT_STEEPNESS = 0.01;
    private static final int MIN_VOTES_FOR_BOOST = 10;
    private static final int MAX_VOTES_FOR_BOOST = 500;

    public Album {
        if (score < 1.0) {
            score = computeScore(rating, votes);
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Album from(String string) {
        return MAPPER.readValue(string.trim(), Album.class);
    }

    @Override
    public String toString() {
        return MAPPER.writeValueAsString(this);
    }

    private static double computeScore(double rating, int votes) {
        if (votes < MIN_VOTES_FOR_BOOST) {
            return Math.round(rating * 1000.0) / 1000.0;
        }

        int clamped = Math.min(votes, MAX_VOTES_FOR_BOOST);
        double k = clamped < SIGMOID_MIDPOINT ? LEFT_STEEPNESS : RIGHT_STEEPNESS;
        double boost = 1.0 / (1.0 + Math.exp(-k * (clamped - SIGMOID_MIDPOINT)));

        return Math.round((rating + boost) * 1000.0) / 1000.0;
    }

    public static final class Builder {
        private double score;
        private double rating;
        private int votes;
        private List<String> artists;
        private String album;
        private List<String> artistIds;
        private String albumId;
        private List<String> genres;
        private String type;
        private Instant date;

        private Builder() {
        }

        public Builder score(double score) {
            this.score = score;
            return this;
        }

        public Builder rating(double rating) {
            this.rating = rating;
            return this;
        }

        public Builder votes(int votes) {
            this.votes = votes;
            return this;
        }

        public Builder artists(List<String> artists) {
            this.artists = artists;
            return this;
        }

        public Builder album(String album) {
            this.album = album;
            return this;
        }

        public Builder artistIds(List<String> artistIds) {
            this.artistIds = artistIds;
            return this;
        }

        public Builder albumId(String albumId) {
            this.albumId = albumId;
            return this;
        }

        public Builder genres(List<String> genres) {
            this.genres = genres;
            return this;
        }

        public Builder type(String type) {
            this.type = type;
            return this;
        }

        public Builder date(Instant date) {
            this.date = date;
            return this;
        }

        public Album build() {
            return new Album(score, rating, votes, artists, album, artistIds, albumId, genres, type, date);
        }
    }
}
