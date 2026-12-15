package com.delverlab.server.device.dto;

import java.util.UUID;

public record DeviceResponse(
		UUID id,
		String name,
		String platform
) {
}
