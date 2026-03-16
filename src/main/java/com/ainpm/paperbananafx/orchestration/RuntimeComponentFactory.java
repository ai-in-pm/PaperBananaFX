package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.agents.CriticAgent;
import com.ainpm.paperbananafx.agents.VisualizerAgent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.speech.MockSttGateway;
import com.ainpm.paperbananafx.speech.MockTtsGateway;
import com.ainpm.paperbananafx.speech.ProviderSttGateway;
import com.ainpm.paperbananafx.speech.ProviderTtsGateway;
import com.ainpm.paperbananafx.speech.SttGateway;
import com.ainpm.paperbananafx.speech.TtsGateway;
import com.ainpm.paperbananafx.storage.SessionPersistenceService;

public class RuntimeComponentFactory {
    private final AppConfig config;

    public RuntimeComponentFactory(AppConfig config) {
        this.config = config;
    }

    public AppConfig config() {
        return config;
    }

    public SttGateway createSttGateway(String sessionInput) {
        ModelApiClient modelClient = providerClientOrNull();
        if (config.useProviderSpeech() && modelClient != null) {
            return new ProviderSttGateway(modelClient, sessionInput);
        }
        return new MockSttGateway();
    }

    public TtsGateway createTtsGateway() {
        ModelApiClient modelClient = providerClientOrNull();
        if (config.useProviderSpeech() && modelClient != null) {
            return new ProviderTtsGateway(modelClient);
        }
        return new MockTtsGateway();
    }

    public VisualizerAgent createVisualizerAgent() {
        ModelApiClient modelClient = providerClientOrNull();
        return modelClient == null || !config.useProviderModels() ? new VisualizerAgent() : new VisualizerAgent(modelClient);
    }

    public CriticAgent createCriticAgent() {
        ModelApiClient modelClient = providerClientOrNull();
        return modelClient == null || !config.useProviderModels() ? new CriticAgent() : new CriticAgent(modelClient);
    }

    public SessionPersistenceService createPersistenceService(SessionState session, EventBus eventBus) {
        return new SessionPersistenceService(config, session, eventBus);
    }

    private ModelApiClient providerClientOrNull() {
        ModelApiClient client = new ModelApiClient(config);
        return client.isConfigured() ? client : null;
    }
}
