package com.delverlab.server.experiment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateExperimentRequest(
		@NotBlank
		@Size(max = 200)
		String name
) {
}
