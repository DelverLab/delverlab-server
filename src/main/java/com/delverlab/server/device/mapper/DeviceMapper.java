package com.delverlab.server.device.mapper;

import com.delverlab.server.device.dto.DeviceResponse;
import com.delverlab.server.device.entity.DeviceEntity;
import org.springframework.stereotype.Component;

@Component
public class DeviceMapper {

	public DeviceResponse toResponse(DeviceEntity entity) {
		return new DeviceResponse(entity.getId(), entity.getName(), entity.getPlatform());
	}

}
