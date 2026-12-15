package com.delverlab.server.build.dto;

import java.time.Instant;
import java.util.UUID;

public record BuildResponse(
		UUID id,
		UUID templateId,
		UUID schemaVersionId,
		String version,
		String platform,
		Instant uploadedAt
) {
}
