package com.delverlab.server.schema.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SchemaVariableId implements Serializable {

	@Column(name = "schema_version_id", nullable = false)
	private UUID schemaVersionId;

	@Column(name = "variable_id", nullable = false)
	private UUID variableId;

	public SchemaVariableId(UUID schemaVersionId, UUID variableId) {
		this.schemaVersionId = schemaVersionId;
		this.variableId = variableId;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof SchemaVariableId other)) {
			return false;
		}
		return Objects.equals(schemaVersionId, other.schemaVersionId)
				&& Objects.equals(variableId, other.variableId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(schemaVersionId, variableId);
	}

}
