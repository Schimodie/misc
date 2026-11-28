package org.schimodie.albums_to_listen_to.client;

import org.schimodie.albums_to_listen_to.bean.Pair;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class LastFMClient {
    private static final String ROOT_URL = "http://ws.audioscrobbler.com/2.0/";
    private static final String API_KEY = "1c291f687b142a017916d4b6606e9335";
    private static final String DEFAULT_USERNAME = "Schimodie";
    private static final Pair API_KEY_PAIR = new Pair("api_key", API_KEY);
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public JsonNode getAlbumInfo(String artist, String album) {
        return getJsonResponse(makeParameters("album.getinfo",
                Pair.encodedOf("artist", artist),
                Pair.encodedOf("album", album),
                Pair.encodedOf("username", DEFAULT_USERNAME)));
    }

    private static JsonNode getJsonResponse(List<Pair> parameters) {
        String params = parameters.stream()
                .map(parameter -> "&" + parameter.first() + '=' + parameter.second())
                .collect(Collectors.joining());
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ROOT_URL + "?format=json" + params))
                .header("User-Agent", "robot/schimodie")
                .GET()
                .build();

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return MAPPER.readTree(response.body());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static List<Pair> makeParameters(String method, Pair... parameters) {
        List<Pair> params = new ArrayList<>(List.of(API_KEY_PAIR, Pair.encodedOf("method", method)));
        Collections.addAll(params, parameters);
        Collections.sort(params);
        return params;
    }
}
