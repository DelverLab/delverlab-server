package com.delverlab.server.design.dto;

import java.util.UUID;

public record DesignLevelResponse(
		UUID id,
		UUID designVersionId,
		int depth,
		String name
) {
}
