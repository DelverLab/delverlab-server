package com.delverlab.server.schema.dto;

import com.delverlab.server.schema.model.ValueOwner;
import tools.jackson.databind.JsonNode;

public record UpsertSchemaVariableRequest(
		ValueOwner owner,
		Boolean required,
		JsonNode defaultValue,
		JsonNode constraints
) {
}
