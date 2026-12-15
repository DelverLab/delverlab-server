package com.delverlab.server.variable.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class VariableValidationException extends ResourceValidationException {

	public VariableValidationException(String detail) {
		super("Invalid variable", detail);
	}

}
