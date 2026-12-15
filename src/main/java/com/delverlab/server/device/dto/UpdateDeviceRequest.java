package com.delverlab.server.device.dto;

import jakarta.validation.constraints.Size;

public record UpdateDeviceRequest(
		@Size(max = 100)
		String name,
		@Size(max = 100)
		String platform
) {
}
