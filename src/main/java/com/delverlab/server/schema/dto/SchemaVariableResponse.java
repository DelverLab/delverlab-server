package com.delverlab.server.schema.dto;

import java.util.UUID;

import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;
import tools.jackson.databind.JsonNode;

public record SchemaVariableResponse(
		UUID variableId,
		String key,
		VariableKind kind,
		DataType dataType,
		String unit,
		String label,
		ValueOwner owner,
		boolean required,
		JsonNode defaultValue,
		JsonNode constraints
) {
}
