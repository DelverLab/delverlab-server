package com.delverlab.server.common.exception;

import org.springframework.http.HttpStatus;

public abstract class ResourceNotFoundException extends ApiException {

	protected ResourceNotFoundException(String title, String detail) {
		super(HttpStatus.NOT_FOUND, title, detail);
	}

}
