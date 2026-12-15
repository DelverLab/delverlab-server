package com.delverlab.server.design.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class DesignValidationException extends ResourceValidationException {

	public DesignValidationException(String detail) {
		super("Invalid design configuration", detail);
	}

}
