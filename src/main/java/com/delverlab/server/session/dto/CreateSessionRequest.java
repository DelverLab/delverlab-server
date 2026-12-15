package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.session.model.PlanSource;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record CreateSessionRequest(
		UUID id,
		@NotNull
		UUID buildId,
		UUID experimentId,
		UUID designVersionId,
		UUID conditionId,
		UUID participantId,
		UUID deviceId,
		@NotNull
		PlanSource planSource,
		Long seed,
		JsonNode plan,
		Instant startedAt,
		Instant endedAt
) {
}
