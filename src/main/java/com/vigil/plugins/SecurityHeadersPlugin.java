package com.vigil.plugins;

import com.vigil.model.Finding;
import com.vigil.model.Severity;

import java.net.http.HttpHeaders;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SecurityHeadersPlugin implements PassivePlugin {
    private static final Map<String, Severity> REQUIRED_HEADERS = Map.of(
            "Content-Security-Policy", Severity.MEDIUM,
            "X-Frame-Options", Severity.LOW,
            "X-Content-Type-Options", Severity.LOW,
            "Referrer-Policy", Severity.LOW,
            "Permissions-Policy", Severity.LOW
    );

    private static final List<String> LEAK_HEADERS = List.of(
            "Server",
            "X-Powered-By",
            "X-AspNet-Version",
            "X-AspNetMvc-Version",
            "X-Generator",
            "X-Runtime",
            "Via",
            "X-Served-By"
    );

    @Override
    public String getPluginName() {
        return "SecurityHeadersAudit";
    }

    @Override
    public List<Finding> find(String url, HttpResponse<String> response) {
        List<Finding> findings = new ArrayList<>();
        HttpHeaders headers = response.headers();
        for (Map.Entry<String, Severity> entry : REQUIRED_HEADERS.entrySet()) {
            String headerName = entry.getKey();
            Severity severity = entry.getValue();

            if (headers.firstValue(headerName).isEmpty()) {
                findings.add(new Finding(getPluginName(),"En-tête manquant : " + headerName, severity, url,"L'en-tête HTTP " + headerName + " est absent de la réponse.","Configurer le serveur web pour envoyer l'en-tête " + headerName + "."));
            }
        }

        if (url.startsWith("https://") && headers.firstValue("Strict-Transport-Security").isEmpty()) {
            findings.add(new Finding(getPluginName(), "En-tête manquant : Strict-Transport-Security (HSTS)", Severity.MEDIUM, url, "Connexion HTTPS active sans politique HSTS imposée.", "Ajouter 'Strict-Transport-Security: max-age=31536000; includeSubDomains'."));
        }
        for (String leakHeader : LEAK_HEADERS) {
            headers.firstValue(leakHeader).ifPresent(value -> findings.add(new Finding(getPluginName(), "Divulgation d'information : " + leakHeader, Severity.INFO, url, "En-tête " + leakHeader + " exposé : " + value, "Masquer ou supprimer l'en-tête " + leakHeader + " dans la configuration du serveur.")));
        }

        return findings;
    }
}