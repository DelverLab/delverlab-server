package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record IngestSessionNodeRequest(
		@NotNull
		UUID id,
		UUID parentId,
		UUID designNodeId,
		@NotBlank
		String levelName,
		String name,
		@NotNull
		@Min(0)
		Integer position,
		Instant startedAt,
		Instant endedAt
) {
}
