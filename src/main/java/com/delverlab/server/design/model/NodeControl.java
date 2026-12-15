package com.delverlab.server.design.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum NodeControl implements ApiEnum {

	SERVER("server"),
	BUILD("build");

	@EnumeratedValue
	private final String value;

	NodeControl(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static NodeControl fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (NodeControl control : values()) {
			if (control.value.equalsIgnoreCase(raw) || control.name().equalsIgnoreCase(raw)) {
				return control;
			}
		}
		throw new IllegalArgumentException("Unknown node control: " + raw);
	}

}
