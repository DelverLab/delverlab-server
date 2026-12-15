package com.delverlab.server.design.dto;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record DesignFactorResponse(
		UUID id,
		UUID nodeId,
		UUID variableId,
		JsonNode levels
) {
}
