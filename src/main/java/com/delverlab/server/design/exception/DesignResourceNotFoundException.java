package com.delverlab.server.design.exception;

import com.delverlab.server.common.exception.ResourceNotFoundException;

public class DesignResourceNotFoundException extends ResourceNotFoundException {

	public DesignResourceNotFoundException(String title, String detail) {
		super(title, detail);
	}

}
