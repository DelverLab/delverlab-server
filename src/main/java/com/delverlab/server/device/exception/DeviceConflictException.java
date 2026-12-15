package com.delverlab.server.device.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class DeviceConflictException extends ResourceConflictException {

	public DeviceConflictException(String name) {
		super("Device already exists", "Device with name '" + name + "' already exists");
	}

}
