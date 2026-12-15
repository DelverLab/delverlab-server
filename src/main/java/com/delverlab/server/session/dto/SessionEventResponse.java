package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

import tools.jackson.databind.JsonNode;

public record SessionEventResponse(
		UUID id,
		UUID sessionNodeId,
		String kind,
		JsonNode data,
		Instant at
) {
}
