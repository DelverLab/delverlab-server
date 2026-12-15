package com.delverlab.server.session.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum ValueSource implements ApiEnum {

	SERVER("server"),
	BUILD("build"),
	RUNTIME("runtime"),
	DEFAULT("default");

	@EnumeratedValue
	private final String value;

	ValueSource(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static ValueSource fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (ValueSource source : values()) {
			if (source.value.equalsIgnoreCase(raw) || source.name().equalsIgnoreCase(raw)) {
				return source;
			}
		}
		throw new IllegalArgumentException("Unknown value source: " + raw);
	}

}
