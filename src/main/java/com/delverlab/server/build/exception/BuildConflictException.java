package com.delverlab.server.build.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class BuildConflictException extends ResourceConflictException {

	public BuildConflictException(String title, String detail) {
		super(title, detail);
	}

}
