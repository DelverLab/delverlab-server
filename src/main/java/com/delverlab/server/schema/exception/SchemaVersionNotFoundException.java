package com.delverlab.server.schema.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class SchemaVersionNotFoundException extends ResourceNotFoundException {

	public SchemaVersionNotFoundException(UUID id) {
		super("Schema version not found", "Schema version '" + id + "' does not exist");
	}

}
