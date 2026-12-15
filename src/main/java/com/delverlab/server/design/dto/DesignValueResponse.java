package com.delverlab.server.design.dto;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record DesignValueResponse(
		UUID id,
		UUID nodeId,
		UUID conditionId,
		UUID variableId,
		JsonNode value
) {
}
