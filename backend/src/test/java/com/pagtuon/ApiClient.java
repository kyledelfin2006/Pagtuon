package com.pagtuon;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A small stand-in for a browser. It keeps cookies by hand, because Java's cookie store refuses to send
 * Secure cookies over plain HTTP.
 */
public class ApiClient {

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final AtomicInteger NEXT_IP = new AtomicInteger();

    private final String baseUrl;
    private final String ip;
    private final Map<String, String> cookies = new LinkedHashMap<>();
    private String csrfHeader;
    private String csrfToken;

    ApiClient(int port) {
        this.baseUrl = "http://localhost:" + port;
        int n = NEXT_IP.incrementAndGet();
        this.ip = "203.0." + (n / 250) + "." + (n % 250 + 1);
    }

    public record Response(int status, String body, HttpResponse<String> raw) {

        public JsonNode json() {
            return JSON.readTree(body);
        }

        public String code() {
            return json().path("code").asString();
        }

        public List<String> setCookies() {
            return raw.headers().allValues("set-cookie");
        }

        public String header(String name) {
            return raw.headers().firstValue(name).orElse(null);
        }
    }

    public Response get(String path) {
        return send(request(path).GET());
    }

    public Response post(String path, Object body) {
        return postRaw(path, body instanceof String text ? text : JSON.writeValueAsString(body));
    }

    public Response postRaw(String path, String body) {
        HttpRequest.Builder request = request(path)
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(body));
        if (csrfToken != null) {
            request.header(csrfHeader, csrfToken);
        }
        return send(request);
    }

    public ApiClient fetchCsrf() {
        JsonNode token = get("/api/auth/csrf").json();
        csrfHeader = token.get("headerName").asString();
        csrfToken = token.get("token").asString();
        return this;
    }

    public ApiClient forgetCsrf() {
        csrfToken = null;
        return this;
    }

    public Map<String, String> cookies() {
        return cookies;
    }

    public HttpRequest.Builder request(String path) {
        HttpRequest.Builder request =
                HttpRequest.newBuilder(URI.create(baseUrl + path)).header("X-Forwarded-For", ip);
        if (!cookies.isEmpty()) {
            request.header("Cookie", String.join("; ",
                    cookies.entrySet().stream().map(c -> c.getKey() + "=" + c.getValue()).toList()));
        }
        return request;
    }

    public Response send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = HTTP.send(request.build(), BodyHandlers.ofString());
            for (String cookie : response.headers().allValues("set-cookie")) {
                String[] pair = cookie.split(";", 2)[0].split("=", 2);
                if (pair[1].isEmpty()) {
                    cookies.remove(pair[0]);
                } else {
                    cookies.put(pair[0], pair[1]);
                }
            }
            return new Response(response.statusCode(), response.body(), response);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
