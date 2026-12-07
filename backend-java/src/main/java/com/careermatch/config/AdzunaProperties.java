package com.careermatch.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "careermatch.adzuna")
public record AdzunaProperties(String appId, String appKey, List<String> countries) {

    public boolean isConfigured() {
        return appId != null && !appId.isBlank() && appKey != null && !appKey.isBlank();
    }
}
