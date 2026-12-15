package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record IngestSessionEventRequest(
		@NotNull
		UUID id,
		@NotNull
		UUID sessionNodeId,
		@NotBlank
		String kind,
		JsonNode data,
		@NotNull
		Instant at
) {
}
