package com.ainpm.paperbananafx.telemetry;

public record TelemetrySnapshot(
        long latencyMs,
        long tokensIn,
        long tokensOut,
        int critiqueCount,
        int uploadCount,
        int previewCount,
        double confidence,
        double faithfulness,
        double readability,
        double speechLevel,
        long tick
) {
}
