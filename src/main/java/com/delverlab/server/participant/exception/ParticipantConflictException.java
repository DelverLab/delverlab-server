package com.delverlab.server.participant.exception;

import com.delverlab.server.common.exception.ResourceConflictException;

public class ParticipantConflictException extends ResourceConflictException {

	public ParticipantConflictException(String code) {
		super("Participant already exists", "Participant with code '" + code + "' already exists in this experiment");
	}

}
