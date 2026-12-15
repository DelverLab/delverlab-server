package com.delverlab.server.schema.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceConflictException;

public class SchemaVersionImmutableException extends ResourceConflictException {

	public SchemaVersionImmutableException(UUID id) {
		super("Schema version is published",
				"Schema version '" + id + "' is published and cannot be modified; create a new version instead");
	}

}
