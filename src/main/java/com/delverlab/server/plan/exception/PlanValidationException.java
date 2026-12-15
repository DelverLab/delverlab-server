package com.delverlab.server.plan.exception;

import com.delverlab.server.common.exception.ResourceValidationException;

public class PlanValidationException extends ResourceValidationException {

	public PlanValidationException(String detail) {
		super("Invalid plan input", detail);
	}

}
