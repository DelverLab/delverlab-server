package com.delverlab.server.schema.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class SchemaValidationException extends ResourceValidationException {

	public SchemaValidationException(String detail) {
		super("Invalid schema definition", detail);
	}

}
