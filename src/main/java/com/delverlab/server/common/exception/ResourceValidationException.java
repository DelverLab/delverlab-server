package com.delverlab.server.common.exception;

import org.springframework.http.HttpStatus;

public abstract class ResourceValidationException extends ApiException {

	protected ResourceValidationException(String title, String detail) {
		super(HttpStatus.BAD_REQUEST, title, detail);
	}

}
