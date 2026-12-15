package com.delverlab.server.design.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DesignVersionResponse(
		UUID id,
		UUID experimentId,
		int version,
		UUID schemaVersionId,
		UUID basedOnId,
		boolean locked,
		Instant createdAt,
		List<DesignLevelResponse> levels,
		List<ConditionResponse> conditions,
		List<DesignNodeResponse> nodes,
		List<DesignValueResponse> values,
		List<DesignFactorResponse> factors
) {
}
