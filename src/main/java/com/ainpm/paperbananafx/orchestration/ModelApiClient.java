package com.ainpm.paperbananafx.orchestration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ModelApiClient {
    private final AppConfig config;
    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public ModelApiClient(AppConfig config) {
        this.config = config;
        this.apiKey = config.resolveApiKey();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(config.requestTimeoutMs()))
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public JsonNode requestStructuredJson(String systemPrompt, String userPrompt) {
        String response = requestChat(systemPrompt, userPrompt, true);
        try {
            return mapper.readTree(response);
        } catch (IOException ex) {
            throw new RuntimeException("Model response is not valid JSON", ex);
        }
    }

    public String requestText(String systemPrompt, String userPrompt) {
        return requestChat(systemPrompt, userPrompt, false);
    }

    private String requestChat(String systemPrompt, String userPrompt, boolean forceJson) {
        if (!isConfigured()) {
            throw new IllegalStateException("Model API key is not configured");
        }

        ObjectNode root = mapper.createObjectNode();
        root.put("model", config.modelName());
        root.put("temperature", 0.2);

        ObjectNode systemMessage = mapper.createObjectNode();
        systemMessage.put("role", "system");
        systemMessage.put("content", systemPrompt);

        ObjectNode userMessage = mapper.createObjectNode();
        userMessage.put("role", "user");
        userMessage.put("content", userPrompt);

        root.putArray("messages").add(systemMessage).add(userMessage);
        if (forceJson) {
            ObjectNode responseFormat = mapper.createObjectNode();
            responseFormat.put("type", "json_object");
            root.set("response_format", responseFormat);
        }

        String body;
        try {
            body = mapper.writeValueAsString(root);
        } catch (IOException ex) {
            throw new RuntimeException("Failed to encode model request", ex);
        }

        RuntimeException lastFailure = null;
        int attempts = Math.max(1, config.maxRetries() + 1);

        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(config.baseUrl() + "/v1/chat/completions"))
                        .timeout(Duration.ofMillis(config.requestTimeoutMs()))
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    throw new RuntimeException("Model call failed with HTTP " + response.statusCode() + ": " + response.body());
                }

                JsonNode json = mapper.readTree(response.body());
                JsonNode content = json.path("choices").path(0).path("message").path("content");
                if (content.isMissingNode() || content.isNull()) {
                    throw new RuntimeException("Model response does not contain choices[0].message.content");
                }
                return content.asText();
            } catch (Exception ex) {
                lastFailure = new RuntimeException("Model request failed on attempt " + attempt, ex);
                if (attempt < attempts) {
                    try {
                        Thread.sleep(220L * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Model request interrupted", interrupted);
                    }
                }
            }
        }

        throw lastFailure == null ? new RuntimeException("Model request failed") : lastFailure;
    }
}
