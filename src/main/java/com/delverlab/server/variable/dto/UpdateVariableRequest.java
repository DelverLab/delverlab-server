package com.delverlab.server.variable.dto;

import jakarta.validation.constraints.Size;

public record UpdateVariableRequest(
		@Size(max = 200)
		String label,

		@Size(max = 2000)
		String description
) {
}
