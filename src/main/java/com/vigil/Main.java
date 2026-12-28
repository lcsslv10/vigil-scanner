package com.vigil;

import com.vigil.core.Crawler;
import com.vigil.core.SafeHttpClient;
import com.vigil.model.Finding;
import com.vigil.plugins.PassivePlugin;
import com.vigil.plugins.SecurityHeadersPlugin;

import java.util.List;
import java.util.Scanner;

public class Main {

    private static final int DEFAULT_MAX_PAGES = 20;

    public static void main(String[] args) {
        String targetUrl;

        if (args.length > 0) {
            targetUrl = args[0];
        } else {
            Scanner scanner = new Scanner(System.in);
            System.out.print("[?] URL cible (ex: http://localhost:8080) : ");
            targetUrl = scanner.nextLine().trim();
        }

        if (targetUrl.isEmpty() || (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://"))) {
            System.err.println("[!] L'URL doit commencer par http:// ou https://");
            return;
        }

        System.out.println("\n=== Vigil - Passive Web Security Audit ===");
        System.out.println("[*] Cible : " + targetUrl);
        System.out.println("[*] Limite : " + DEFAULT_MAX_PAGES + " pages\n");

        SafeHttpClient httpClient = new SafeHttpClient(500);
        List<PassivePlugin> plugins = List.of(
                new SecurityHeadersPlugin()
        );
        Crawler crawler = new Crawler(httpClient, plugins, DEFAULT_MAX_PAGES);

        List<Finding> findings = crawler.crawl(targetUrl);

        System.out.println("\n=== Résultats (" + findings.size() + " alerte(s)) ===");
        if (findings.isEmpty()) {
            System.out.println("[+] Aucun problème détecté par les plugins actifs.");
            return;
        }

        for (Finding finding : findings) {
            System.out.println("------------------------------------------");
            System.out.println(finding);
        }
        System.out.println("------------------------------------------");
    }
}
