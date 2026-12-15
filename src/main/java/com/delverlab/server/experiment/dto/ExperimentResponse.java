package com.delverlab.server.experiment.dto;

import java.time.Instant;
import java.util.UUID;

public record ExperimentResponse(
		UUID id,
		UUID templateId,
		String name,
		UUID activeDesignVersionId,
		Instant createdAt
) {
}
