package com.ainpm.paperbananafx.events;

import java.time.Instant;

public record AppEvent(EventType type, String message, Object payload, Instant timestamp) {
    public static AppEvent of(EventType type, String message) {
        return new AppEvent(type, message, null, Instant.now());
    }

    public static AppEvent of(EventType type, String message, Object payload) {
        return new AppEvent(type, message, payload, Instant.now());
    }
}
