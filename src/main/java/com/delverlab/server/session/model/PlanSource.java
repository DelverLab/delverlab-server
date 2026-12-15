package com.delverlab.server.session.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum PlanSource implements ApiEnum {

	LIVE("live"),
	TICKET("ticket"),
	EMBEDDED("embedded"),
	BUILD("build");

	@EnumeratedValue
	private final String value;

	PlanSource(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static PlanSource fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (PlanSource source : values()) {
			if (source.value.equalsIgnoreCase(raw) || source.name().equalsIgnoreCase(raw)) {
				return source;
			}
		}
		throw new IllegalArgumentException("Unknown plan source: " + raw);
	}

}
