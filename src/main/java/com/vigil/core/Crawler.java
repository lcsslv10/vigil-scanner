package com.vigil.core;

import com.vigil.model.Finding;
import com.vigil.plugins.PassivePlugin;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URI;
import java.net.http.HttpResponse;
import java.util.*;

public class Crawler {

    private final SafeHttpClient httpClient;
    private final List<PassivePlugin> plugins;
    private final int maxPages;

    public Crawler(SafeHttpClient httpClient, List<PassivePlugin> plugins, int maxPages) {
        this.httpClient = httpClient;
        this.plugins = plugins;
        this.maxPages = maxPages;
    }

    public List<Finding> crawl(String startUrl) {
        List<Finding> finds = new ArrayList<>();
        Set<String> visitedURLs = new HashSet<>();
        Queue<String> queue = new LinkedList<>();

        String targetHost = extractHost(startUrl);
        if (targetHost == null) {
            System.err.println("[!] URL de départ invalide : " + startUrl);
            return finds;
        }

        queue.add(normalizeUrl(startUrl));

        while (!queue.isEmpty() && visitedURLs.size() < maxPages) {
            String currentUrl = queue.poll();
            if (currentUrl == null || visitedURLs.contains(currentUrl)) {
                continue;
            }
            visitedURLs.add(currentUrl);
            System.out.println("[*] Scan (" + visitedURLs.size() + "/" + maxPages + ") : " + currentUrl);

            Optional<HttpResponse<String>> responseOpt = httpClient.get(currentUrl);
            if (responseOpt.isEmpty()) {
                continue;
            }
            HttpResponse<String> response = responseOpt.get();

            for (PassivePlugin plugin : plugins) {
                finds.addAll(plugin.find(currentUrl, response));
            }

            String contentType = response.headers().firstValue("Content-Type").orElse("");
            if (contentType.contains("text/html") && response.body() != null) {
                extractLinks(currentUrl, response.body(), targetHost, visitedURLs, queue);
            }
        }

        return finds;
    }

    private void extractLinks(String baseUrl, String html, String targetHost,
                              Set<String> visited, Queue<String> queue) {
        Document doc = Jsoup.parse(html, baseUrl);

        for (Element link : doc.select("a[href]")) {
            String cleanUrl = normalizeUrl(link.absUrl("href"));

            if (cleanUrl != null
                    && (cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://"))
                    && targetHost.equalsIgnoreCase(extractHost(cleanUrl))
                    && !visited.contains(cleanUrl)) {
                queue.add(cleanUrl);
            }
        }
    }

    private String extractHost(String url) {
        try {
            return URI.create(url).getHost();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String normalizeUrl(String url) {
        if (url == null) return null;
        int hashIndex = url.indexOf('#');
        if (hashIndex != -1) {
            return url.substring(0, hashIndex);
        }
        return url;
    }
}
