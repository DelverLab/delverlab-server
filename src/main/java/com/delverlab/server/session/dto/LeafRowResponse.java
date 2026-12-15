package com.delverlab.server.session.dto;

import java.util.UUID;

import com.delverlab.server.session.model.PlanSource;
import tools.jackson.databind.JsonNode;

public record LeafRowResponse(
		UUID sessionId,
		String participant,
		String condition,
		String parentName,
		int leafNum,
		PlanSource planSource,
		JsonNode params,
		JsonNode results
) {
}
