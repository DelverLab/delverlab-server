package com.delverlab.server.session.dto;

import java.time.Instant;

public record UpdateSessionRequest(
		Instant startedAt,
		Instant endedAt
) {
}
