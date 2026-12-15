package com.delverlab.server.design.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateConditionRequest(
		@NotBlank
		@Size(max = 100)
		String key,
		@Min(1)
		Integer targetCount
) {
}
