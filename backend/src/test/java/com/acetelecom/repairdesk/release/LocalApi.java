package com.acetelecom.repairdesk.release;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * HTTP helper for the local release checks. Refuses any host other than localhost.
 */
final class LocalApi {

    static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final String base;

    LocalApi(String base) {
        URI uri = URI.create(base);
        String host = uri.getHost();
        if (host == null || !(host.equals("localhost") || host.equals("127.0.0.1"))) {
            throw new IllegalStateException("Release checks run only against the local API, not " + base);
        }
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    Response get(String path, String token) throws Exception {
        return send("GET", path, token, null);
    }

    Response post(String path, String token, Object body) throws Exception {
        return send("POST", path, token, body);
    }

    Response put(String path, String token, Object body) throws Exception {
        return send("PUT", path, token, body);
    }

    String login(String username, String password) throws Exception {
        Response response = post("/auth/login", null, Map.of(
                "username", username,
                "password", password,
                "companyCode", "ace"));
        if (response.status() != 200) {
            throw new AssertionError(username + " sign-in returned " + response.status() + " " + response.body());
        }
        String token = response.json().path("token").asText();
        if (token == null || token.isBlank()) {
            throw new AssertionError(username + " sign-in returned no token");
        }
        return token;
    }

    private Response send(String method, String path, String token, Object body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        } else if ("GET".equals(method)) {
            builder.GET();
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body() == null ? "" : response.body());
    }

    record Response(int status, String body) {
        JsonNode json() throws Exception {
            if (body() == null || body().isBlank()) {
                return JSON.nullNode();
            }
            return JSON.readTree(body());
        }

        void expect(int expected, String label) {
            if (status() != expected) {
                throw new AssertionError(label + " returned " + status() + ", expected " + expected + ". " + body());
            }
        }
    }
}
