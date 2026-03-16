package com.ainpm.paperbananafx.speech;

import com.ainpm.paperbananafx.orchestration.ModelApiClient;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class ProviderSttGateway implements SttGateway {
    private final ModelApiClient modelApiClient;
    private final String seedUtterance;

    public ProviderSttGateway(ModelApiClient modelApiClient, String seedUtterance) {
        this.modelApiClient = modelApiClient;
        this.seedUtterance = seedUtterance == null ? "" : seedUtterance;
    }

    @Override
    public List<String> transcribeStream() {
        try {
            JsonNode response = modelApiClient.requestStructuredJson(
                    "You are a real-time speech transcription adapter.",
                    "Split the utterance into 3-5 incremental transcript partials as JSON {\"partials\": [\"...\"]}. Utterance: " + seedUtterance
            );

            JsonNode partials = response.path("partials");
            if (partials.isArray() && !partials.isEmpty()) {
                List<String> values = new ArrayList<>();
                for (JsonNode partial : partials) {
                    String text = partial.asText().trim();
                    if (!text.isEmpty()) {
                        values.add(text);
                    }
                }
                if (!values.isEmpty()) {
                    return values;
                }
            }
        } catch (Exception ignored) {
            // Fall back to local segmentation when provider call fails.
        }

        return fallbackPartials(seedUtterance);
    }

    private static List<String> fallbackPartials(String utterance) {
        String cleaned = utterance == null ? "" : utterance.trim();
        if (cleaned.isBlank()) {
            return List.of("listening", "capturing voice", "ready");
        }

        String[] words = cleaned.split("\\s+");
        List<String> partials = new ArrayList<>();
        int chunkSize = Math.max(1, words.length / 3);
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < words.length; i++) {
            if (current.length() > 0) {
                current.append(' ');
            }
            current.append(words[i]);

            if ((i + 1) % chunkSize == 0 || i == words.length - 1) {
                partials.add(current.toString());
                current = new StringBuilder();
            }
        }

        return partials;
    }
}
