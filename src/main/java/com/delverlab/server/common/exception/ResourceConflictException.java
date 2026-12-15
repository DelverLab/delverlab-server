package com.delverlab.server.common.exception;

import org.springframework.http.HttpStatus;

public abstract class ResourceConflictException extends ApiException {

	protected ResourceConflictException(String title, String detail) {
		super(HttpStatus.CONFLICT, title, detail);
	}

}
