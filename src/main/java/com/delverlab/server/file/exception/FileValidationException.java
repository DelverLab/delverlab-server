package com.delverlab.server.file.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class FileValidationException extends ResourceValidationException {

	public FileValidationException(String detail) {
		super("Invalid file request", detail);
	}

}
