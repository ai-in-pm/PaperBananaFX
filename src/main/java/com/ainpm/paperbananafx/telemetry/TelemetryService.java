package com.ainpm.paperbananafx.telemetry;

import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.events.EventType;
import com.ainpm.paperbananafx.orchestration.SessionState;
import javafx.concurrent.ScheduledService;
import javafx.concurrent.Task;
import javafx.util.Duration;

public class TelemetryService extends ScheduledService<TelemetrySnapshot> {
    private final SessionState session;
    private final EventBus eventBus;

    public TelemetryService(SessionState session, EventBus eventBus) {
        this.session = session;
        this.eventBus = eventBus;
        setPeriod(Duration.millis(250));
        setDelay(Duration.ZERO);
        setRestartOnFailure(true);

        setOnSucceeded(event -> {
            TelemetrySnapshot snapshot = getValue();
            eventBus.publish(AppEvent.of(EventType.METRICS_UPDATED, "Metrics updated", snapshot));
            if (session.isFinished()) {
                cancel();
            }
        });
    }

    @Override
    protected Task<TelemetrySnapshot> createTask() {
        return new Task<>() {
            @Override
            protected TelemetrySnapshot call() {
                return session.metrics().snapshot();
            }
        };
    }
}
