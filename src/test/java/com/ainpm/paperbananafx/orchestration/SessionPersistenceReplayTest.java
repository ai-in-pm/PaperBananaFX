package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.events.EventType;
import com.ainpm.paperbananafx.storage.SessionPersistenceService;
import com.ainpm.paperbananafx.telemetry.TelemetrySnapshot;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionPersistenceReplayTest {
	@Test
	void persistenceWritesAndReplayReads() throws Exception {
		Path tempRoot = Files.createTempDirectory("paperbanana-test-");
		AppConfig config = new AppConfig(
				"mock",
				"mock",
				"https://api.openai.com",
				"OPENAI_API_KEY",
				"gpt-4o-mini",
				5000,
				0,
				tempRoot.toString()
		);

		EventBus eventBus = new EventBus();
		SessionState session = SessionManager.create("draw a method figure", new SessionSettings(false, false, false));

		Path sessionDir;
		try (SessionPersistenceService persistence = new SessionPersistenceService(config, session, eventBus)) {
			persistence.start();
			sessionDir = persistence.sessionDir();

			eventBus.publish(AppEvent.of(EventType.SESSION_STARTED, "started"));
			eventBus.publish(AppEvent.of(EventType.METRICS_UPDATED, "metrics", new TelemetrySnapshot(10, 2, 3, 1, 0, 1, 0.7, 0.8, 0.75, 0.1, 1)));
			eventBus.publish(AppEvent.of(EventType.SESSION_COMPLETED, "done"));
		}

		SessionReplayLoader loader = new SessionReplayLoader();
		List<AppEvent> events = loader.loadEvents(sessionDir);
		List<TelemetrySnapshot> telemetry = loader.loadTelemetry(sessionDir);

		assertFalse(events.isEmpty());
		assertTrue(events.stream().anyMatch(e -> e.type() == EventType.SESSION_STARTED));
		assertFalse(telemetry.isEmpty());
	}
}
