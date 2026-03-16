package com.ainpm.paperbananafx.agents;

import com.ainpm.paperbananafx.orchestration.ModelApiClient;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.paint.Color;

public class VisualizerAgent {
    private final ModelApiClient modelApiClient;

    public VisualizerAgent() {
        this.modelApiClient = null;
    }

    public VisualizerAgent(ModelApiClient modelApiClient) {
        this.modelApiClient = modelApiClient;
    }

    public PreviewFrame render(ScenePlan plan, PreviewFrame bestSoFar, int iteration) {
        if (modelApiClient != null) {
            try {
                JsonNode response = modelApiClient.requestStructuredJson(
                        "You are a visualization planner that outputs JSON only.",
                        "Generate JSON with keys caption, confidence, colorToneHex for iteration " + iteration
                                + ". Plan title: " + plan.title()
                                + ". Style: " + plan.styleGuide()
                                + ". Node count: " + plan.nodes().size()
                );

                String caption = response.path("caption").asText("Draft " + iteration + " | " + plan.styleGuide());
                double confidence = clamp01(response.path("confidence").asDouble(0.46 + (iteration * 0.14)));
                String colorHex = response.path("colorToneHex").asText("#1d4ed8");
                Color tone = parseColorOrDefault(colorHex, iteration);

                return new PreviewFrame(iteration, caption, confidence, tone);
            } catch (Exception ignored) {
                // Use deterministic fallback if provider call fails.
            }
        }

        double confidence = Math.min(0.98, 0.46 + (iteration * 0.14));
        Color tone = fallbackColor(iteration);
        String caption = "Draft " + iteration + " | " + plan.styleGuide() + " | nodes=" + plan.nodes().size();
        return new PreviewFrame(iteration, caption, confidence, tone);
    }

    private static Color parseColorOrDefault(String value, int iteration) {
        try {
            return Color.web(value);
        } catch (Exception ignored) {
            return fallbackColor(iteration);
        }
    }

    private static Color fallbackColor(int iteration) {
        return switch (iteration) {
            case 1 -> Color.web("#475569");
            case 2 -> Color.web("#0f766e");
            default -> Color.web("#1d4ed8");
        };
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
