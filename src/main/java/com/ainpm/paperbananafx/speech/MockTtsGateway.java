package com.ainpm.paperbananafx.speech;

import java.util.concurrent.CompletableFuture;

public class MockTtsGateway implements TtsGateway {
    @Override
    public void speakAsync(String message) {
        CompletableFuture.runAsync(() -> {
            // Placeholder for provider adapter integration.
        });
    }
}
