package com.delverlab.server.plan.dto;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PreviewPlanRequest(
		@NotNull
		UUID designVersionId,
		UUID conditionId,
		@NotNull
		Long seed,
		@Min(0)
		Integer participantIndex
) {
}
