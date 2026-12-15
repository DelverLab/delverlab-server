package com.delverlab.server.schema.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class SchemaVariableNotFoundException extends ResourceNotFoundException {

	public SchemaVariableNotFoundException(UUID schemaVersionId, UUID variableId) {
		super("Schema variable not found",
				"Variable '" + variableId + "' is not declared in schema version '" + schemaVersionId + "'");
	}

}
