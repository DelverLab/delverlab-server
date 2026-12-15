package com.delverlab.server.plan.dto;

import java.util.List;
import java.util.UUID;

public record SessionPlanResponse(
		String prngAlgorithm,
		UUID designVersionId,
		UUID schemaVersionId,
		String schemaHash,
		UUID conditionId,
		String conditionKey,
		long seed,
		int participantIndex,
		int leafCount,
		List<PlanNodeResponse> roots
) {
}
