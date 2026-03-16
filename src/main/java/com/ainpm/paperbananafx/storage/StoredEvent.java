package com.ainpm.paperbananafx.storage;

import com.ainpm.paperbananafx.events.EventType;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record StoredEvent(
		EventType type,
		String message,
		Instant timestamp,
		String payloadType,
		JsonNode payload
) {
}
