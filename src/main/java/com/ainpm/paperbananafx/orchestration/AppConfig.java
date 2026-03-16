package com.ainpm.paperbananafx.orchestration;

import java.nio.file.Path;

public record AppConfig(
        String speechProvider,
        String modelProvider,
        String baseUrl,
        String apiKeyEnvVar,
        String modelName,
        int requestTimeoutMs,
        int maxRetries,
        String storageDir
) {
    public static AppConfig defaults() {
        return new AppConfig(
                "mock",
                "mock",
                "https://api.openai.com",
                "OPENAI_API_KEY",
                "gpt-4o-mini",
                12_000,
                2,
                "%APPDATA%/PaperBananaFX/sessions"
        );
    }

    public boolean useProviderSpeech() {
        return "provider".equalsIgnoreCase(speechProvider);
    }

    public boolean useProviderModels() {
        return "provider".equalsIgnoreCase(modelProvider);
    }

    public String resolveApiKey() {
        String key = System.getenv(apiKeyEnvVar);
        return key == null ? "" : key.trim();
    }

    public Path resolveStorageDir() {
        String appData = System.getenv("APPDATA");
        String normalized = storageDir == null || storageDir.isBlank() ? "%APPDATA%/PaperBananaFX/sessions" : storageDir;
        if (normalized.contains("%APPDATA%") && appData != null && !appData.isBlank()) {
            normalized = normalized.replace("%APPDATA%", appData.replace('\\', '/'));
        }
        return Path.of(normalized).toAbsolutePath().normalize();
    }
}
