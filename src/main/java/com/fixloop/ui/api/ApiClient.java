package com.fixloop.ui.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.UUID;
import java.util.prefs.Preferences;

/**
 * HTTP/JSON + multipart REST client communicating with the FixLoop Spring Boot backend.
 * Mirrors the token storage, error formatting, and 401 session-expiry behavior of common.js.
 */
public class ApiClient {

    public static class ApiException extends RuntimeException {
        private final int status;

        public ApiException(int status, String message) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }
    }

    public record BinaryFile(byte[] bytes, String contentType) {}

    private static final Preferences PREFS = Preferences.userNodeForPackage(ApiClient.class);
    private static final String TOKEN_PREF_KEY = "fixloop_jwt";

    private final String baseUrl;
    private final HttpClient http;
    private final ObjectMapper mapper;
    private volatile String token;
    private volatile Runnable onUnauthorized;

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        String saved = PREFS.get(TOKEN_PREF_KEY, "");
        this.token = saved.isBlank() ? null : saved;
    }

    public void setOnUnauthorized(Runnable onUnauthorized) {
        this.onUnauthorized = onUnauthorized;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = (token == null || token.isBlank()) ? null : token;
        if (this.token == null) {
            PREFS.remove(TOKEN_PREF_KEY);
        } else {
            PREFS.put(TOKEN_PREF_KEY, this.token);
        }
    }

    public <T> T get(String path, Class<T> type) {
        return sendJson("GET", path, null, type, null);
    }

    public <T> T get(String path, TypeReference<T> typeRef) {
        return sendJson("GET", path, null, null, typeRef);
    }

    public <T> T post(String path, Object body, Class<T> type) {
        return sendJson("POST", path, body, type, null);
    }

    public <T> T put(String path, Object body, Class<T> type) {
        return sendJson("PUT", path, body, type, null);
    }

    public void delete(String path) {
        sendJson("DELETE", path, null, Void.class, null);
    }

    public <T> T postMultipart(String path, File file, Class<T> type) {
        try {
            String boundary = "----FixLoopBoundary" + UUID.randomUUID().toString().replace("-", "");
            byte[] fileBytes = Files.readAllBytes(file.toPath());
            String mime = detectMime(file.getName());

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Disposition: form-data; name=\"file\"; filename=\""
                    + file.getName().replace("\"", "") + "\"\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(fileBytes);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest.Builder rb = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()));
            if (token != null) {
                rb.header("Authorization", "Bearer " + token);
            }

            HttpResponse<byte[]> res = execute(rb.build());
            return parseResponse(path, res, type, null);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                throw new ApiException(0, "Request cancelled.");
            }
            throw new ApiException(0, "Cannot reach the server. Check your connection and try again.");
        }
    }

    public BinaryFile getBytes(String path) {
        HttpRequest.Builder rb = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .GET();
        if (token != null) {
            rb.header("Authorization", "Bearer " + token);
        }
        HttpResponse<byte[]> res = execute(rb.build());
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            handleError(path, res.statusCode(), res.body());
        }
        String ct = res.headers().firstValue("Content-Type").orElse("application/octet-stream");
        return new BinaryFile(res.body(), ct);
    }

    private <T> T sendJson(String method, String path, Object body, Class<T> type, TypeReference<T> typeRef) {
        try {
            HttpRequest.Builder rb = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(45))
                    .header("Content-Type", "application/json");
            if (token != null) {
                rb.header("Authorization", "Bearer " + token);
            }
            HttpRequest.BodyPublisher pub = body != null
                    ? HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body), StandardCharsets.UTF_8)
                    : ("POST".equals(method) || "PUT".equals(method))
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.noBody();

            rb.method(method, pub);
            HttpResponse<byte[]> res = execute(rb.build());
            return parseResponse(path, res, type, typeRef);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(0, "Cannot reach the server. Check your connection and try again.");
        }
    }

    private HttpResponse<byte[]> execute(HttpRequest req) {
        try {
            return http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Request cancelled.");
        } catch (IOException e) {
            throw new ApiException(0, "Cannot reach the server. Check your connection and try again.");
        }
    }

    private <T> T parseResponse(String path, HttpResponse<byte[]> res, Class<T> type, TypeReference<T> typeRef)
            throws IOException {
        if (res.statusCode() < 200 || res.statusCode() >= 300) {
            handleError(path, res.statusCode(), res.body());
        }
        if (res.statusCode() == 204 || type == Void.class || res.body() == null || res.body().length == 0) {
            return null;
        }
        if (typeRef != null) {
            return mapper.readValue(res.body(), typeRef);
        }
        return mapper.readValue(res.body(), type);
    }

    private void handleError(String path, int status, byte[] body) {
        String msg = status == 413 ? "The file is larger than 5 MB."
                : status == 401 ? "Session expired. Please sign in again."
                : status >= 502 ? "Service temporarily unavailable. Please try again."
                : "Something went wrong.";
        if (body != null && body.length > 0) {
            try {
                JsonNode node = mapper.readTree(body);
                if (node != null && node.hasNonNull("message")) {
                    String m = node.get("message").asText();
                    if (!m.isBlank()) msg = m;
                }
            } catch (Exception ignored) {
            }
        }
        if (status == 401 && token != null && !path.startsWith("/api/auth/login")) {
            setToken(null);
            if (onUnauthorized != null) {
                onUnauthorized.run();
            }
        }
        throw new ApiException(status, msg);
    }

    private static String detectMime(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }
}
