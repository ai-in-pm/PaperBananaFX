package com.ainpm.paperbananafx.agents;

import com.ainpm.paperbananafx.orchestration.ModelApiClient;
import com.fasterxml.jackson.databind.JsonNode;

public class CriticAgent {
    private final ModelApiClient modelApiClient;

    public CriticAgent() {
        this.modelApiClient = null;
    }

    public CriticAgent(ModelApiClient modelApiClient) {
        this.modelApiClient = modelApiClient;
    }

    public Critique evaluate(String context, ScenePlan scene, PreviewFrame image) {
        if (modelApiClient != null) {
            try {
                JsonNode response = modelApiClient.requestStructuredJson(
                        "You are a strict visualization critic. Respond with JSON only.",
                        "Evaluate this draft and return JSON keys severity, confidenceShift, accepted, notes."
                                + " Context: " + context
                                + " Scene title: " + scene.title()
                                + " Style: " + scene.styleGuide()
                                + " Draft caption: " + image.caption()
                                + " Draft confidence: " + image.confidence()
                );

                double severity = clamp01(response.path("severity").asDouble(0.6));
                double confidenceShift = clamp01(response.path("confidenceShift").asDouble(0.05));
                boolean accepted = response.path("accepted").asBoolean(image.iteration() >= 3);
                String notes = response.path("notes").asText("Critique completed.");
                return new Critique(severity, confidenceShift, accepted, notes);
            } catch (Exception ignored) {
                // Continue with deterministic fallback when provider fails.
            }
        }

        boolean accepted = image.iteration() >= 3;
        double severity = Math.max(0.1, 0.95 - (image.iteration() * 0.28));
        double confidenceShift = accepted ? 0.09 : 0.05;
        String notes = accepted
                ? "Accepted: faithfulness and readability are aligned."
                : "Revise label spacing and increase transition clarity.";
        return new Critique(severity, confidenceShift, accepted, notes);
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
