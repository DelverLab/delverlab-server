package com.delverlab.server.file.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class FileNotFoundException extends ResourceNotFoundException {

	public FileNotFoundException(UUID id) {
		super("File not found", "File with id '" + id + "' was not found");
	}

}
