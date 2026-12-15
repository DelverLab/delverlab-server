package com.delverlab.server.variable.exception;

import com.delverlab.server.common.exception.ResourceConflictException;
import com.delverlab.server.variable.model.VariableKind;

public class VariableConflictException extends ResourceConflictException {

	public VariableConflictException(String key, VariableKind kind) {
		super("Variable already exists",
				"Variable with key '" + key + "' and kind '" + kind.value() + "' already exists in this template");
	}

}
