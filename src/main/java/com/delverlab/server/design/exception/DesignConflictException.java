package com.delverlab.server.design.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class DesignConflictException extends ResourceConflictException {

	public DesignConflictException(String title, String detail) {
		super(title, detail);
	}

}
