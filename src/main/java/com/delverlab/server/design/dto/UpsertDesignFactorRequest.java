package com.delverlab.server.design.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record UpsertDesignFactorRequest(
		@NotNull
		UUID variableId,
		@NotNull
		JsonNode levels
) {
}
