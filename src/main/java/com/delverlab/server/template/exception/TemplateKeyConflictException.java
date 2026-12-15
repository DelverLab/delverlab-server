package com.delverlab.server.template.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class TemplateKeyConflictException extends ResourceConflictException {

	public TemplateKeyConflictException(String key) {
		super("Template key already exists", "Template with key '" + key + "' already exists");
	}

}
