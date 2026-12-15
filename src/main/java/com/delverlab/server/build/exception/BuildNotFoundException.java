package com.delverlab.server.build.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class BuildNotFoundException extends ResourceNotFoundException {

	public BuildNotFoundException(UUID id) {
		super("Build not found", "Build '" + id + "' does not exist");
	}

}
