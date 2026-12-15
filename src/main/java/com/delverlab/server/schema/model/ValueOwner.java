package com.delverlab.server.schema.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum ValueOwner implements ApiEnum {

	SERVER("server"),
	BUILD("build"),
	RUNTIME("runtime");

	@EnumeratedValue
	private final String value;

	ValueOwner(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static ValueOwner fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (ValueOwner owner : values()) {
			if (owner.value.equalsIgnoreCase(raw) || owner.name().equalsIgnoreCase(raw)) {
				return owner;
			}
		}
		throw new IllegalArgumentException("Unknown value owner: " + raw);
	}

}
