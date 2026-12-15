package com.delverlab.server.file.dto;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterFileRequest(
		UUID id,
		UUID sessionNodeId,
		@NotBlank
		@Size(max = 50)
		String kind,
		@NotBlank
		@Size(max = 200)
		String name,
		@Size(max = 150)
		String contentType,
		@Min(0)
		Long sizeBytes,
		@NotBlank
		@Pattern(regexp = "^[0-9a-fA-F]{64}$", message = "must be a 64-character hex SHA-256 digest")
		String sha256
) {
}
