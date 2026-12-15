package com.delverlab.server.design.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum Ordering implements ApiEnum {

	FIXED("fixed"),
	RANDOM("random"),
	COUNTERBALANCE("counterbalance"),
	LATIN_SQUARE("latin_square");

	@EnumeratedValue
	private final String value;

	Ordering(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static Ordering fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (Ordering ordering : values()) {
			if (ordering.value.equalsIgnoreCase(raw) || ordering.name().equalsIgnoreCase(raw)) {
				return ordering;
			}
		}
		throw new IllegalArgumentException("Unknown ordering: " + raw);
	}

}
