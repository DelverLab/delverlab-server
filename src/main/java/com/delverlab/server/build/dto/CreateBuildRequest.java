package com.delverlab.server.build.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBuildRequest(
		@NotNull
		UUID schemaVersionId,

		@NotBlank
		@Size(max = 100)
		String version,

		@Size(max = 100)
		String platform,

		@Size(max = 128)
		String schemaHash
) {
}
