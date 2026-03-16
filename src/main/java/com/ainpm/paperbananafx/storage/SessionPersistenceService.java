package com.ainpm.paperbananafx.storage;

import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.events.EventBus;
import com.ainpm.paperbananafx.events.EventType;
import com.ainpm.paperbananafx.orchestration.AppConfig;
import com.ainpm.paperbananafx.orchestration.SessionState;
import com.ainpm.paperbananafx.telemetry.TelemetrySnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Map;

public class SessionPersistenceService implements AutoCloseable {
	private final SessionState session;
	private final EventBus eventBus;
	private final Path sessionDir;
	private final ObjectMapper mapper;

	private BufferedWriter eventsWriter;
	private BufferedWriter telemetryWriter;
	private Runnable unsubscribe;

	public SessionPersistenceService(AppConfig config, SessionState session, EventBus eventBus) {
		this.session = session;
		this.eventBus = eventBus;
		this.sessionDir = config.resolveStorageDir().resolve(session.sessionId().toString());
		this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
	}

	public synchronized void start() throws IOException {
		Files.createDirectories(sessionDir);

		writeSessionFile();
		eventsWriter = Files.newBufferedWriter(
				sessionDir.resolve("events.jsonl"),
				StandardCharsets.UTF_8,
				StandardOpenOption.CREATE,
				StandardOpenOption.APPEND
		);
		telemetryWriter = Files.newBufferedWriter(
				sessionDir.resolve("telemetry.jsonl"),
				StandardCharsets.UTF_8,
				StandardOpenOption.CREATE,
				StandardOpenOption.APPEND
		);

		unsubscribe = eventBus.subscribe(this::onEvent);
	}

	public Path sessionDir() {
		return sessionDir;
	}

	private synchronized void onEvent(AppEvent event) {
		if (eventsWriter == null || telemetryWriter == null) {
			return;
		}

		try {
			com.fasterxml.jackson.databind.JsonNode payloadNode = safeToTree(event.payload());
			StoredEvent stored = new StoredEvent(
					event.type(),
					event.message(),
					event.timestamp(),
					event.payload() == null ? "null" : event.payload().getClass().getName(),
					payloadNode
			);
			eventsWriter.write(mapper.writeValueAsString(stored));
			eventsWriter.newLine();
			eventsWriter.flush();

			if (event.type() == EventType.METRICS_UPDATED && event.payload() instanceof TelemetrySnapshot snapshot) {
				telemetryWriter.write(mapper.writeValueAsString(snapshot));
				telemetryWriter.newLine();
				telemetryWriter.flush();
			}

			if (event.type() == EventType.SESSION_COMPLETED || event.type() == EventType.SESSION_INTERRUPTED) {
				close();
			}
		} catch (Exception ignored) {
			// Recording failures should not break interactive orchestration.
		}
	}

	private com.fasterxml.jackson.databind.JsonNode safeToTree(Object payload) {
		if (payload == null) {
			return mapper.nullNode();
		}
		if (payload instanceof String || payload instanceof Number || payload instanceof Boolean) {
			return mapper.valueToTree(payload);
		}
		if (payload instanceof TelemetrySnapshot
				|| payload instanceof com.ainpm.paperbananafx.agents.Critique
				|| payload instanceof com.ainpm.paperbananafx.agents.ScenePlan
				|| payload instanceof com.ainpm.paperbananafx.events.AgentStatusUpdate) {
			try {
				return mapper.valueToTree(payload);
			} catch (Exception ignored) {
				// Fall through to toString fallback.
			}
		}
		return mapper.valueToTree(payload.toString());
	}

	private void writeSessionFile() throws IOException {
		Map<String, Object> sessionJson = Map.of(
				"sessionId", session.sessionId().toString(),
				"input", session.input(),
				"settings", session.settings(),
				"createdAt", Instant.now().toString()
		);
		Files.writeString(
				sessionDir.resolve("session.json"),
				mapper.writeValueAsString(sessionJson),
				StandardCharsets.UTF_8,
				StandardOpenOption.CREATE,
				StandardOpenOption.TRUNCATE_EXISTING
		);
	}

	@Override
	public synchronized void close() throws IOException {
		if (unsubscribe != null) {
			unsubscribe.run();
			unsubscribe = null;
		}
		if (eventsWriter != null) {
			eventsWriter.close();
			eventsWriter = null;
		}
		if (telemetryWriter != null) {
			telemetryWriter.close();
			telemetryWriter = null;
		}
	}
}
