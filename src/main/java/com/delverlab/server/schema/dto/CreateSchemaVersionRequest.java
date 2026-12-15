package com.delverlab.server.schema.dto;

import java.util.List;
import java.util.UUID;

public record CreateSchemaVersionRequest(
		List<String> expectedLevels,
		UUID basedOnSchemaVersionId
) {
}
