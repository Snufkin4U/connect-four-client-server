package org.example;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

// class that handles talking with the server (API client)
public class ApiClient {
    private final String base;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    // constructor that saves the base url of the server
    public ApiClient(String baseUrl) {
        this.base = baseUrl.replaceAll("/+$", "");
    }

    // create a new game room
    public boolean createRoom(String room) throws Exception {
        var uri = URI.create(base + "/room/create?code=" + enc(room));
        var req = HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.noBody()).build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        return res.statusCode() >= 200 && res.statusCode() < 300;
    }

    // join an existing game room
    public boolean joinRoom(String room) throws Exception {
        var uri = URI.create(base + "/room/join?code=" + enc(room));
        var req = HttpRequest.newBuilder(uri).POST(HttpRequest.BodyPublishers.noBody()).build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        return res.statusCode() >= 200 && res.statusCode() < 300;
    }

    // get the current game state from the server
    public GameState getState(String room) throws Exception {
        var uri = URI.create(base + "/room/state?code=" + enc(room));
        var req = HttpRequest.newBuilder(uri).GET().build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 200 && res.statusCode() < 300) {
            return mapper.readValue(res.body(), GameState.class);
        }
        throw new IllegalStateException("State HTTP " + res.statusCode());
    }

    // play one turn in the game
    public GameState playTurn(String room, int player, int column) throws Exception {
        var body = String.format("{\"column\":%d,\"room\":\"%s\",\"player\":%d}", column, esc(room), player);
        var req = HttpRequest.newBuilder(URI.create(base + "/room/play"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() >= 200 && res.statusCode() < 300) {
            try { return mapper.readValue(res.body(), GameState.class); }
            catch (Exception ignore) { return null; }
        }
        throw new IllegalStateException("Play HTTP " + res.statusCode() + ": " + res.body());
    }

    // helper: encode string for url
    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    // helper: escape string for json
    private static String esc(String s) {
        return s.replace("\\","\\\\").replace("\"","\\\"");
    }
}
