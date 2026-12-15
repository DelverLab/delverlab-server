package com.delverlab.server.template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateTemplateRequest(
		@NotBlank
		@Size(max = 100)
		@Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "must be lowercase snake_case starting with a letter")
		String key,

		@NotBlank
		@Size(max = 200)
		String name
) {
}
