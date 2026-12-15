package com.delverlab.server.design.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record UpsertDesignValueRequest(
		UUID conditionId,
		@NotNull
		UUID variableId,
		@NotNull
		JsonNode value
) {
}
