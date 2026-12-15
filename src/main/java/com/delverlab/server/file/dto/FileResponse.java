package com.delverlab.server.file.dto;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.file.model.FileStatus;

public record FileResponse(
		UUID id,
		UUID sessionId,
		UUID sessionNodeId,
		String kind,
		String name,
		String storageKey,
		String contentType,
		Long sizeBytes,
		String sha256,
		FileStatus status,
		Instant createdAt
) {
}
