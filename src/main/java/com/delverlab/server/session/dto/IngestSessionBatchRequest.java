package com.delverlab.server.session.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.Valid;

public record IngestSessionBatchRequest(
		Instant startedAt,
		Instant endedAt,
		@Valid
		List<IngestSessionNodeRequest> nodes,
		@Valid
		List<IngestRecordedValueRequest> values,
		@Valid
		List<IngestSessionEventRequest> events
) {
}
