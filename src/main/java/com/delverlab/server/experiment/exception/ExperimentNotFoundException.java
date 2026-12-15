package com.delverlab.server.experiment.exception;

import java.util.UUID;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class ExperimentNotFoundException extends ResourceNotFoundException {

	public ExperimentNotFoundException(UUID id) {
		super("Experiment not found", "Experiment with id '" + id + "' was not found");
	}

}
