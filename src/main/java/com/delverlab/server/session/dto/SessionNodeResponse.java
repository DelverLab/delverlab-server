package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.UUID;

public record SessionNodeResponse(
		UUID id,
		UUID sessionId,
		UUID parentId,
		UUID designNodeId,
		String levelName,
		String name,
		int position,
		Instant startedAt,
		Instant endedAt
) {
}
