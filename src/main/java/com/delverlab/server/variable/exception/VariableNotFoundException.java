package com.delverlab.server.variable.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class VariableNotFoundException extends ResourceNotFoundException {

	public VariableNotFoundException(UUID id) {
		super("Variable not found", "Variable '" + id + "' does not exist");
	}

}
