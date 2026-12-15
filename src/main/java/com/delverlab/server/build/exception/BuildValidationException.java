package com.delverlab.server.build.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class BuildValidationException extends ResourceValidationException {

	public BuildValidationException(String detail) {
		super("Invalid build registration", detail);
	}

}
