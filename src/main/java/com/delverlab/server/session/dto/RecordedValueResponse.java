package com.delverlab.server.session.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.session.model.ValueSource;
import tools.jackson.databind.JsonNode;

public record RecordedValueResponse(
		UUID sessionNodeId,
		UUID variableId,
		String variableKey,
		JsonNode value,
		ValueSource source,
		JsonNode plannedValue,
		Instant recordedAt,
		BigDecimal valueNum,
		String valueText
) {
}
