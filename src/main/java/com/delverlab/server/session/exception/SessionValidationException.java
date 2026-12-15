package com.delverlab.server.session.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class SessionValidationException extends ResourceValidationException {

	public SessionValidationException(String detail) {
		super("Invalid session request", detail);
	}

}
