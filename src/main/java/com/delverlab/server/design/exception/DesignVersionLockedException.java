package com.delverlab.server.design.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceConflictException;

public class DesignVersionLockedException extends ResourceConflictException {

	public DesignVersionLockedException(UUID id) {
		super(
				"Design version is locked",
				"Design version '" + id + "' is locked and cannot be modified; create a new version instead"
		);
	}

}
