package com.delverlab.server.design.dto;

import java.time.Instant;
import java.util.UUID;

public record DesignVersionSummaryResponse(
		UUID id,
		UUID experimentId,
		int version,
		UUID schemaVersionId,
		UUID basedOnId,
		boolean locked,
		Instant createdAt
) {
}
