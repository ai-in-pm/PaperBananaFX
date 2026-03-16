package com.ainpm.paperbananafx.orchestration;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.Map;

public final class AppConfigLoader {
    private AppConfigLoader() {
    }

    public static AppConfig load() {
        AppConfig base = loadFromResource();
        return applyEnvironmentOverrides(base);
    }

    private static AppConfig loadFromResource() {
        try (InputStream in = AppConfigLoader.class.getResourceAsStream("/com/ainpm/paperbananafx/app-config.json")) {
            if (in == null) {
                return AppConfig.defaults();
            }
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(in, AppConfig.class);
        } catch (Exception ignored) {
            return AppConfig.defaults();
        }
    }

    private static AppConfig applyEnvironmentOverrides(AppConfig config) {
        Map<String, String> env = System.getenv();

        String speechProvider = env.getOrDefault("PAPERBANANAFX_SPEECH_PROVIDER", config.speechProvider());
        String modelProvider = env.getOrDefault("PAPERBANANAFX_MODEL_PROVIDER", config.modelProvider());
        String baseUrl = env.getOrDefault("PAPERBANANAFX_BASE_URL", config.baseUrl());
        String apiKeyEnvVar = env.getOrDefault("PAPERBANANAFX_API_KEY_ENV", config.apiKeyEnvVar());
        String modelName = env.getOrDefault("PAPERBANANAFX_MODEL_NAME", config.modelName());
        String storageDir = env.getOrDefault("PAPERBANANAFX_STORAGE_DIR", config.storageDir());

        int timeoutMs = parseInt(env.get("PAPERBANANAFX_TIMEOUT_MS"), config.requestTimeoutMs());
        int retries = parseInt(env.get("PAPERBANANAFX_MAX_RETRIES"), config.maxRetries());

        return new AppConfig(speechProvider, modelProvider, baseUrl, apiKeyEnvVar, modelName, timeoutMs, retries, storageDir);
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
