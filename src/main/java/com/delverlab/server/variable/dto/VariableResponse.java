package com.delverlab.server.variable.dto;

import java.util.UUID;

import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;

public record VariableResponse(
		UUID id,
		UUID templateId,
		String key,
		VariableKind kind,
		DataType dataType,
		String unit,
		String label,
		String description,
		UUID replacesVariableId
) {
}
