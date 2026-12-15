package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.session.model.PlanSource;
import tools.jackson.databind.JsonNode;

public record SessionResponse(
		UUID id,
		UUID buildId,
		UUID designVersionId,
		UUID conditionId,
		UUID participantId,
		UUID deviceId,
		PlanSource planSource,
		Long seed,
		JsonNode plan,
		Instant startedAt,
		Instant endedAt,
		Instant syncedAt
) {
}
