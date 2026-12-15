package com.delverlab.server.template.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class TemplateNotFoundException extends ResourceNotFoundException {

	public TemplateNotFoundException(UUID id) {
		super("Template not found", "Template '" + id + "' does not exist");
	}

}
