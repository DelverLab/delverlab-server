package com.delverlab.server.participant.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class ParticipantNotFoundException extends ResourceNotFoundException {

	public ParticipantNotFoundException(UUID id) {
		super("Participant not found", "Participant with id '" + id + "' was not found");
	}

}
