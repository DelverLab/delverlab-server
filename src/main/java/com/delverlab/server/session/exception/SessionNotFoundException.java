package com.delverlab.server.session.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class SessionNotFoundException extends ResourceNotFoundException {

	public SessionNotFoundException(UUID id) {
		super("Session not found", "Session with id '" + id + "' was not found");
	}

}
