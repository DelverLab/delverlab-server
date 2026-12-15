package com.delverlab.server.file.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class FileConflictException extends ResourceConflictException {

	public FileConflictException(String title, String detail) {
		super(title, detail);
	}

}
