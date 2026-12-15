package com.delverlab.server.design.dto;

import java.util.UUID;

public record CreateDesignVersionRequest(
		UUID schemaVersionId,
		UUID basedOnId
) {
}
