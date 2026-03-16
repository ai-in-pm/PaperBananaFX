package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.agents.Critique;
import com.ainpm.paperbananafx.agents.PreviewFrame;
import com.ainpm.paperbananafx.agents.ScenePlan;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class SessionState {
    private final UUID sessionId = UUID.randomUUID();
    private final String input;
    private final SessionSettings settings;
    private final SessionMetrics metrics = new SessionMetrics();
    private final AtomicBoolean finished = new AtomicBoolean(false);
    private final AtomicBoolean interrupted = new AtomicBoolean(false);
    private final Map<String, String> agentStatuses = new ConcurrentHashMap<>();
    private final AtomicReference<ScenePlan> latestPlan = new AtomicReference<>();
    private final AtomicReference<PreviewFrame> latestPreview = new AtomicReference<>();
    private final AtomicReference<Critique> latestCritique = new AtomicReference<>();

    public SessionState(String input, SessionSettings settings) {
        this.input = input;
        this.settings = settings;
    }

    public UUID sessionId() {
        return sessionId;
    }

    public String input() {
        return input;
    }

    public SessionSettings settings() {
        return settings;
    }

    public SessionMetrics metrics() {
        return metrics;
    }

    public boolean isFinished() {
        return finished.get();
    }

    public void markFinished() {
        finished.set(true);
    }

    public boolean isInterrupted() {
        return interrupted.get();
    }

    public void markInterrupted() {
        interrupted.set(true);
        finished.set(true);
    }

    public void updateAgentStatus(String agentName, String status) {
        agentStatuses.put(agentName, status);
    }

    public Map<String, String> agentStatuses() {
        return agentStatuses;
    }

    public AtomicReference<ScenePlan> latestPlan() {
        return latestPlan;
    }

    public AtomicReference<PreviewFrame> latestPreview() {
        return latestPreview;
    }

    public AtomicReference<Critique> latestCritique() {
        return latestCritique;
    }
}
