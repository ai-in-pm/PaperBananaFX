package com.ainpm.paperbananafx.events;

import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {
    private final List<Consumer<AppEvent>> subscribers = new CopyOnWriteArrayList<>();

    public Runnable subscribe(Consumer<AppEvent> subscriber) {
        subscribers.add(subscriber);
        return () -> subscribers.remove(subscriber);
    }

    public void publish(AppEvent event) {
        if (Platform.isFxApplicationThread()) {
            dispatch(event);
            return;
        }
        try {
            Platform.runLater(() -> dispatch(event));
        } catch (IllegalStateException ex) {
            dispatch(event);
        }
    }

    private void dispatch(AppEvent event) {
        for (Consumer<AppEvent> subscriber : subscribers) {
            subscriber.accept(event);
        }
    }
}
