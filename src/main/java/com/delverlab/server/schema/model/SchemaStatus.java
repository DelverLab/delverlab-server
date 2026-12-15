package com.delverlab.server.schema.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum SchemaStatus implements ApiEnum {

	DRAFT("draft"),
	PUBLISHED("published");

	@EnumeratedValue
	private final String value;

	SchemaStatus(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static SchemaStatus fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (SchemaStatus status : values()) {
			if (status.value.equalsIgnoreCase(raw) || status.name().equalsIgnoreCase(raw)) {
				return status;
			}
		}
		throw new IllegalArgumentException("Unknown schema status: " + raw);
	}

}
