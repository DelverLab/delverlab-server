package com.delverlab.server.design.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDesignLevelRequest(
		@NotNull
		@Min(0)
		Integer depth,
		@NotBlank
		@Size(max = 100)
		String name
) {
}
