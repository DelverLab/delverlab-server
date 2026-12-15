package com.delverlab.server.design.dto;

import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record EffectiveValueResponse(
		UUID variableId,
		String key,
		JsonNode value,
		String source
) {
}
