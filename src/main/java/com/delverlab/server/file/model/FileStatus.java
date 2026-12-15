package com.delverlab.server.file.model;

import com.delverlab.server.common.model.ApiEnum;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.EnumeratedValue;

public enum FileStatus implements ApiEnum {

	PENDING("pending"),
	COMPLETE("complete");

	@EnumeratedValue
	private final String value;

	FileStatus(String value) {
		this.value = value;
	}

	@Override
	@JsonValue
	public String value() {
		return value;
	}

	@JsonCreator
	public static FileStatus fromValue(String raw) {
		if (raw == null) {
			return null;
		}
		for (FileStatus status : values()) {
			if (status.value.equalsIgnoreCase(raw) || status.name().equalsIgnoreCase(raw)) {
				return status;
			}
		}
		throw new IllegalArgumentException("Unknown file status: " + raw);
	}

}
