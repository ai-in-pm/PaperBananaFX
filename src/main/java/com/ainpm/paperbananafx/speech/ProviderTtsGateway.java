package com.ainpm.paperbananafx.speech;

import com.ainpm.paperbananafx.orchestration.ModelApiClient;

import java.util.concurrent.CompletableFuture;

public class ProviderTtsGateway implements TtsGateway {
    private final ModelApiClient modelApiClient;

    public ProviderTtsGateway(ModelApiClient modelApiClient) {
        this.modelApiClient = modelApiClient;
    }

    @Override
    public void speakAsync(String message) {
        CompletableFuture.runAsync(() -> {
            try {
                modelApiClient.requestText(
                        "You are a TTS adapter. Return a concise speech-ready line.",
                        "Prepare this for spoken output: " + message
                );
            } catch (Exception ignored) {
                // UI should not fail when speech provider is unavailable.
            }
        });
    }
}
