package com.delverlab.server.design.dto;

import java.util.UUID;

public record ConditionResponse(
		UUID id,
		UUID designVersionId,
		String key,
		Integer targetCount
) {
}
