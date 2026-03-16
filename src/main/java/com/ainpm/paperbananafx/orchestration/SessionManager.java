package com.ainpm.paperbananafx.orchestration;

public final class SessionManager {
    private SessionManager() {
    }

    public static SessionState create(String input, SessionSettings settings) {
        return new SessionState(input, settings);
    }
}
