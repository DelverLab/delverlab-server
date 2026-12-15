package com.delverlab.server.template.dto;

import java.time.Instant;
import java.util.UUID;

public record TemplateResponse(
		UUID id,
		String key,
		String name,
		Instant createdAt
) {
}
