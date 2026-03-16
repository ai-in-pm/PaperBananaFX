package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.agents.ChatAgent;
import com.ainpm.paperbananafx.agents.CriticAgent;
import com.ainpm.paperbananafx.agents.Critique;
import com.ainpm.paperbananafx.agents.Ingestor;
import com.ainpm.paperbananafx.agents.IntentParser;
import com.ainpm.paperbananafx.agents.PlannerAgent;
import com.ainpm.paperbananafx.agents.PreviewFrame;
import com.ainpm.paperbananafx.agents.RetrieverAgent;
import com.ainpm.paperbananafx.agents.ScenePlan;
import com.ainpm.paperbananafx.agents.StylistAgent;
import com.ainpm.paperbananafx.agents.VisualizerAgent;
import com.ainpm.paperbananafx.events.AgentStatusUpdate;
import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.events.EventType;
import com.ainpm.paperbananafx.speech.SttGateway;
import com.ainpm.paperbananafx.speech.TtsGateway;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PaperBananaRealtimeService extends Service<Void> {
    private static final int MAX_ITERS = 4;

    private final SessionState session;
    private final EventBus eventBus;
    private final SttGateway sttGateway;
    private final TtsGateway ttsGateway;

    private final IntentParser intentParser = new IntentParser();
    private final ChatAgent chatAgent = new ChatAgent();
    private final Ingestor ingestor = new Ingestor();
    private final RetrieverAgent retrieverAgent = new RetrieverAgent();
    private final PlannerAgent plannerAgent = new PlannerAgent();
    private final StylistAgent stylistAgent = new StylistAgent();
    private final VisualizerAgent visualizerAgent;
    private final CriticAgent criticAgent;

    public PaperBananaRealtimeService(
            SessionState session,
            EventBus eventBus,
            SttGateway sttGateway,
            TtsGateway ttsGateway,
            VisualizerAgent visualizerAgent,
            CriticAgent criticAgent
    ) {
        this.session = session;
        this.eventBus = eventBus;
        this.sttGateway = sttGateway;
        this.ttsGateway = ttsGateway;
        this.visualizerAgent = visualizerAgent;
        this.criticAgent = criticAgent;
    }

    @Override
    protected Task<Void> createTask() {
        return new Task<>() {
            @Override
            protected Void call() {
                eventBus.publish(AppEvent.of(EventType.SESSION_STARTED, "Session started", session));
                session.metrics().addTokensIn(Math.max(18, session.input().length()));

                ExecutorService pool = Executors.newFixedThreadPool(2);
                CompletableFuture<Void> reactive = CompletableFuture.runAsync(() -> runReactiveLoop(this), pool);
                CompletableFuture<Void> deliberative = CompletableFuture.runAsync(() -> runDeliberativeLoop(this), pool);

                try {
                    CompletableFuture.allOf(reactive, deliberative).join();
                } finally {
                    pool.shutdownNow();
                }

                if (isCancelled() || session.isInterrupted()) {
                    session.markInterrupted();
                    eventBus.publish(AppEvent.of(EventType.SESSION_INTERRUPTED, "Session interrupted by user", session));
                } else {
                    session.markFinished();
                    eventBus.publish(AppEvent.of(EventType.SESSION_COMPLETED, "Session completed", session));
                }
                return null;
            }
        };
    }

    @Override
    protected void cancelled() {
        session.markInterrupted();
        super.cancelled();
    }

    private void runReactiveLoop(Task<?> task) {
        if (task.isCancelled() || session.isInterrupted()) {
            return;
        }

        session.updateAgentStatus("IntentParser", "running");
        publishStatus("IntentParser", "running", "Parsing user intent");

        if (session.settings().sttEnabled()) {
            session.updateAgentStatus("SpeechGateway", "running");
            publishStatus("SpeechGateway", "running", "Streaming transcript partials");
            for (String partial : sttGateway.transcribeStream()) {
                if (task.isCancelled()) {
                    return;
                }
                session.metrics().setSpeechLevel(Math.min(1.0, partial.length() / 20.0));
                eventBus.publish(AppEvent.of(EventType.TRANSCRIPT_PARTIAL, "STT partial: " + partial, partial));
                sleepMs(220);
            }
        }

        String intent = intentParser.parse(session.input());
        eventBus.publish(AppEvent.of(EventType.ASSISTANT_ACK, "Intent: " + intent, intent));
        session.updateAgentStatus("IntentParser", "done");
        publishStatus("IntentParser", "done", "Intent parsed");

        session.updateAgentStatus("ChatAgent", "running");
        publishStatus("ChatAgent", "running", "Streaming acknowledgement");
        for (String partial : chatAgent.stream(intent)) {
            if (task.isCancelled()) {
                return;
            }
            eventBus.publish(AppEvent.of(EventType.CHAT_STREAM, partial, partial));
            session.metrics().addTokensOut(partial.length() / 2L);
            sleepMs(250);
        }
        session.updateAgentStatus("ChatAgent", "done");
        publishStatus("ChatAgent", "done", "Ack stream complete");

        if (session.settings().voiceToVoiceEnabled() && session.settings().ttsEnabled()) {
            session.updateAgentStatus("TTSAgent", "running");
            publishStatus("TTSAgent", "running", "Speaking async response");
            ttsGateway.speakAsync("Working on your figure now.");
            sleepMs(150);
            session.updateAgentStatus("TTSAgent", "done");
            publishStatus("TTSAgent", "done", "Speech dispatched");
        }
    }

    private void runDeliberativeLoop(Task<?> task) {
        if (task.isCancelled() || session.isInterrupted()) {
            return;
        }

        session.updateAgentStatus("Ingestor", "running");
        publishStatus("Ingestor", "running", "Extracting context");
        String context = ingestor.extractMethodTextCaptionAssets(session.input());
        sleepMs(200);
        session.updateAgentStatus("Ingestor", "done");
        publishStatus("Ingestor", "done", "Context assembled");

        session.updateAgentStatus("Retriever", "running");
        publishStatus("Retriever", "running", "Ranking references");
        List<String> refs = retrieverAgent.rankByStructureThenTopic(context);
        eventBus.publish(AppEvent.of(EventType.REFERENCES_READY, "References ready: " + refs.size(), refs));
        sleepMs(300);
        session.updateAgentStatus("Retriever", "done");
        publishStatus("Retriever", "done", "References ranked");

        session.updateAgentStatus("Planner", "running");
        publishStatus("Planner", "running", "Building scene graph");
        ScenePlan plan = plannerAgent.buildSceneGraph(context, refs);
        session.latestPlan().set(plan);
        eventBus.publish(AppEvent.of(EventType.PLAN_READY, "Plan ready", plan));
        sleepMs(300);
        session.updateAgentStatus("Planner", "done");
        publishStatus("Planner", "done", "Scene graph built");

        session.updateAgentStatus("Stylist", "running");
        publishStatus("Stylist", "running", "Applying academic style guide");
        ScenePlan styledPlan = stylistAgent.applyAcademicStyleGuide(plan, refs);
        session.latestPlan().set(styledPlan);
        eventBus.publish(AppEvent.of(EventType.STYLE_READY, "Style applied", styledPlan));
        sleepMs(220);
        session.updateAgentStatus("Stylist", "done");
        publishStatus("Stylist", "done", "Style pass complete");

        PreviewFrame best = null;
        Critique critique = null;

        for (int iter = 1; iter <= MAX_ITERS && !task.isCancelled(); iter++) {
            session.updateAgentStatus("Visualizer", "running");
            publishStatus("Visualizer", "running", "Rendering draft " + iter);
            PreviewFrame draft = visualizerAgent.render(styledPlan, best, iter);
            best = draft;
            session.latestPreview().set(draft);
            session.metrics().incrementPreviewCount();
            session.metrics().setConfidence(draft.confidence());
            session.metrics().setFaithfulness(Math.min(1.0, 0.4 + (iter * 0.16)));
            session.metrics().setReadability(Math.min(1.0, 0.38 + (iter * 0.14)));
            eventBus.publish(AppEvent.of(EventType.PREVIEW_READY, "Preview ready: iter " + iter, draft));
            sleepMs(340);
            session.updateAgentStatus("Visualizer", "done");
            publishStatus("Visualizer", "done", "Draft " + iter + " emitted");

            session.updateAgentStatus("Critic", "running");
            publishStatus("Critic", "running", "Scoring draft " + iter);
            critique = criticAgent.evaluate(context, styledPlan, draft);
            session.latestCritique().set(critique);
            session.metrics().incrementCritiqueCount();
            session.metrics().setConfidence(session.metrics().confidence() + critique.confidenceShift());
            eventBus.publish(AppEvent.of(EventType.CRITIQUE_READY, "Critique: " + critique.notes(), critique));
            sleepMs(280);
            session.updateAgentStatus("Critic", "done");
            publishStatus("Critic", "done", critique.accepted() ? "Accepted" : "Needs revision");

            if (critique.accepted()) {
                break;
            }

            session.updateAgentStatus("Planner", "running");
            publishStatus("Planner", "running", "Revising scene graph from critique");
            styledPlan = plannerAgent.reviseFromCritique(styledPlan, critique);
            session.latestPlan().set(styledPlan);
            eventBus.publish(AppEvent.of(EventType.PLAN_READY, "Plan revised after critique", styledPlan));
            sleepMs(180);
            session.updateAgentStatus("Planner", "done");
            publishStatus("Planner", "done", "Revision published");
        }

        session.latestPlan().set(styledPlan);
        session.latestCritique().set(critique);
        session.metrics().addTokensOut(180);
    }

    private void publishStatus(String agentName, String status, String detail) {
        eventBus.publish(AppEvent.of(EventType.AGENT_STATUS, agentName + " " + status, new AgentStatusUpdate(agentName, status, detail)));
    }

    private void sleepMs(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
