package com.delverlab.server.plan.dto;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record ResolvedPlanValue(
		UUID variableId,
		JsonNode value,
		String source
) {
}
