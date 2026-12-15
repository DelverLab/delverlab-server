package com.delverlab.server.design.dto;

import jakarta.validation.constraints.Min;

public record UpdateConditionRequest(
		@Min(1)
		Integer targetCount
) {
}
