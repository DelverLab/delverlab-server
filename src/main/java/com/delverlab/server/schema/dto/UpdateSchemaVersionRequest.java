package com.delverlab.server.schema.dto;

import java.util.List;

public record UpdateSchemaVersionRequest(
		List<String> expectedLevels
) {
}
