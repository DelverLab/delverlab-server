package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.session.model.ValueSource;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record IngestRecordedValueRequest(
		@NotNull
		UUID sessionNodeId,
		@NotNull
		UUID variableId,
		@NotNull
		JsonNode value,
		@NotNull
		ValueSource source,
		JsonNode plannedValue,
		Instant recordedAt
) {
}
