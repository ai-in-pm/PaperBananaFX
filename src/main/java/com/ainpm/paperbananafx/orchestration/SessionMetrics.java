package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.telemetry.TelemetrySnapshot;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class SessionMetrics {
    private final AtomicLong startNanos = new AtomicLong(System.nanoTime());
    private final AtomicLong tokensIn = new AtomicLong();
    private final AtomicLong tokensOut = new AtomicLong();
    private final AtomicInteger critiqueCount = new AtomicInteger();
    private final AtomicInteger uploadCount = new AtomicInteger();
    private final AtomicInteger previewCount = new AtomicInteger();
    private final AtomicReference<Double> confidence = new AtomicReference<>(0.52);
    private final AtomicReference<Double> faithfulness = new AtomicReference<>(0.5);
    private final AtomicReference<Double> readability = new AtomicReference<>(0.5);
    private final AtomicReference<Double> speechLevel = new AtomicReference<>(0.0);
    private final AtomicLong tick = new AtomicLong();

    public void addTokensIn(long value) {
        tokensIn.addAndGet(value);
    }

    public void addTokensOut(long value) {
        tokensOut.addAndGet(value);
    }

    public void incrementCritiqueCount() {
        critiqueCount.incrementAndGet();
    }

    public void incrementUploadCount() {
        uploadCount.incrementAndGet();
    }

    public void incrementPreviewCount() {
        previewCount.incrementAndGet();
    }

    public void setConfidence(double value) {
        confidence.set(clamp01(value));
    }

    public void setFaithfulness(double value) {
        faithfulness.set(clamp01(value));
    }

    public void setReadability(double value) {
        readability.set(clamp01(value));
    }

    public void setSpeechLevel(double value) {
        speechLevel.set(clamp01(value));
    }

    public double confidence() {
        return confidence.get();
    }

    public double faithfulness() {
        return faithfulness.get();
    }

    public double readability() {
        return readability.get();
    }

    public TelemetrySnapshot snapshot() {
        long elapsed = (System.nanoTime() - startNanos.get()) / 1_000_000L;
        return new TelemetrySnapshot(
                elapsed,
                tokensIn.get(),
                tokensOut.get(),
                critiqueCount.get(),
                uploadCount.get(),
                previewCount.get(),
                confidence.get(),
                faithfulness.get(),
                readability.get(),
                speechLevel.get(),
                tick.incrementAndGet()
        );
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
