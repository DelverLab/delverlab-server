package com.delverlab.server.session.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class SessionConflictException extends ResourceConflictException {

	public SessionConflictException(String title, String detail) {
		super(title, detail);
	}

}
