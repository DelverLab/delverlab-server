package com.delverlab.server.variable.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum DataType implements ApiEnum {

	INT("int"),
	FLOAT("float"),
	BOOL("bool"),
	TEXT("text"),
	ENUM("enum"),
	VECTOR3("vector3"),
	JSON("json");

	@EnumeratedValue
	private final String value;

	DataType(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static DataType fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (DataType type : values()) {
			if (type.value.equalsIgnoreCase(raw) || type.name().equalsIgnoreCase(raw)) {
				return type;
			}
		}
		throw new IllegalArgumentException("Unknown data type: " + raw);
	}

}
