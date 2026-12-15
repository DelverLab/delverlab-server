package com.delverlab.server.device.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class DeviceNotFoundException extends ResourceNotFoundException {

	public DeviceNotFoundException(UUID id) {
		super("Device not found", "Device with id '" + id + "' was not found");
	}

}
