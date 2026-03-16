package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class ReplayService extends Service<Void> {
    private final EventBus eventBus;
    private final List<AppEvent> events;

    public ReplayService(EventBus eventBus, List<AppEvent> events) {
        this.eventBus = eventBus;
        this.events = events;
    }

    @Override
    protected Task<Void> createTask() {
        return new Task<>() {
            @Override
            protected Void call() throws Exception {
                Instant previous = null;
                for (AppEvent event : events) {
                    if (isCancelled()) {
                        return null;
                    }
                    if (previous != null) {
                        long delay = Duration.between(previous, event.timestamp()).toMillis();
                        Thread.sleep(Math.max(0L, Math.min(600L, delay)));
                    }
                    eventBus.publish(event);
                    previous = event.timestamp();
                }
                return null;
            }
        };
    }
}
