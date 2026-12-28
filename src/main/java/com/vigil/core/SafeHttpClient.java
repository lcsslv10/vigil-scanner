package com.vigil.core;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

public class SafeHttpClient {

    private final HttpClient client;
    private final long delayMs;
    private final String userAgent;
    private long lastRequestTime = 0;

    public SafeHttpClient(long delayMs) {
        this.delayMs = delayMs;
        this.userAgent = "VigilAuditScanner/0.1 (Security Audit)";
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public Optional<HttpResponse<String>> get(String url) {
        enforceRateLimit();

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", userAgent)
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return Optional.of(response);

        } catch (IllegalArgumentException e) {
            System.err.println("[!] URL invalide ignorée : " + url);
        } catch (IOException | InterruptedException e) {
            System.err.println("[!] Erreur réseau sur " + url + " : " + e.getMessage());
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
        return Optional.empty();
    }

    private synchronized void enforceRateLimit() {
        long now = System.currentTimeMillis();
        long elapsed = now - lastRequestTime;
        if (elapsed < delayMs) {
            try {
                Thread.sleep(delayMs - elapsed);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastRequestTime = System.currentTimeMillis();
    }
}