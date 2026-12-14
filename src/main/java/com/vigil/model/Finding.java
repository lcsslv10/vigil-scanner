package com.vigil.model;

public record Finding(
        String pluginName,
        String title,
        Severity severity,
        String targetUrl,
        String evidence,
        String remediation
) {}