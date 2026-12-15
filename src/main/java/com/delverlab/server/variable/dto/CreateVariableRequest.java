package com.delverlab.server.variable.dto;

import java.util.UUID;

import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateVariableRequest(
		@NotBlank
		@Size(max = 100)
		@Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "must be lowercase snake_case starting with a letter")
		String key,

		@NotNull
		VariableKind kind,

		@NotNull
		DataType dataType,

		@Size(max = 50)
		String unit,

		@Size(max = 200)
		String label,

		@Size(max = 2000)
		String description,

		UUID replacesVariableId
) {
}
