package com.delverlab.server.template.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateTemplateRequest(
		@NotBlank
		@Size(max = 200)
		String name
) {
}
