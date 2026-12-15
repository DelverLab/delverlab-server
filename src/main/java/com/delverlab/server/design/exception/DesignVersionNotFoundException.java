package com.delverlab.server.design.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class DesignVersionNotFoundException extends ResourceNotFoundException {

	public DesignVersionNotFoundException(UUID id) {
		super("Design version not found", "Design version with id '" + id + "' was not found");
	}

}
