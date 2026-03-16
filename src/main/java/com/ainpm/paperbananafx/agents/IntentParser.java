package com.ainpm.paperbananafx.agents;

public class IntentParser {
    public String parse(String input) {
        if (input == null || input.isBlank()) {
            return "Generate a concise visual plan from available context.";
        }
        return "Build a faithful academic figure for: " + input.trim();
    }
}
