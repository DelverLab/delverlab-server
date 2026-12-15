package com.delverlab.server.variable.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum VariableKind implements ApiEnum {

	PARAMETER("parameter"),
	RESULT("result"),
	PARTICIPANT("participant");

	@EnumeratedValue
	private final String value;

	VariableKind(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static VariableKind fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (VariableKind kind : values()) {
			if (kind.value.equalsIgnoreCase(raw) || kind.name().equalsIgnoreCase(raw)) {
				return kind;
			}
		}
		throw new IllegalArgumentException("Unknown variable kind: " + raw);
	}

}
