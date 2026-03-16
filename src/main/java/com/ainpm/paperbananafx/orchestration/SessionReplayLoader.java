package com.ainpm.paperbananafx.orchestration;

import com.ainpm.paperbananafx.events.AppEvent;
import com.ainpm.paperbananafx.storage.StoredEvent;
import com.ainpm.paperbananafx.telemetry.TelemetrySnapshot;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SessionReplayLoader {
	private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

	public List<AppEvent> loadEvents(Path sessionDir) throws IOException {
		Path eventsPath = sessionDir.resolve("events.jsonl");
		List<AppEvent> events = new ArrayList<>();
		if (!Files.exists(eventsPath)) {
			return events;
		}

		for (String line : Files.readAllLines(eventsPath, StandardCharsets.UTF_8)) {
			if (line.isBlank()) {
				continue;
			}
			StoredEvent stored = mapper.readValue(line, StoredEvent.class);
			events.add(new AppEvent(stored.type(), stored.message(), stored.payload(), stored.timestamp()));
		}

		events.sort(Comparator.comparing(AppEvent::timestamp));
		return events;
	}

	public List<TelemetrySnapshot> loadTelemetry(Path sessionDir) throws IOException {
		Path telemetryPath = sessionDir.resolve("telemetry.jsonl");
		List<TelemetrySnapshot> samples = new ArrayList<>();
		if (!Files.exists(telemetryPath)) {
			return samples;
		}

		for (String line : Files.readAllLines(telemetryPath, StandardCharsets.UTF_8)) {
			if (line.isBlank()) {
				continue;
			}
			samples.add(mapper.readValue(line, TelemetrySnapshot.class));
		}

		return samples;
	}
}
