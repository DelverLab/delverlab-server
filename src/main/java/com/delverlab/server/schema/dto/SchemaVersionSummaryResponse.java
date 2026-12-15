package com.delverlab.server.schema.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.model.SchemaStatus;

public record SchemaVersionSummaryResponse(
		UUID id,
		UUID templateId,
		int version,
		SchemaStatus status,
		String hash,
		List<String> expectedLevels,
		Instant createdAt,
		Instant publishedAt
) {
}
