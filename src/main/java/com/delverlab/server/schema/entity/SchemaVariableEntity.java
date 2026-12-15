package com.delverlab.server.schema.entity;

import com.delverlab.server.schema.model.ValueOwner;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "schema_variables")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SchemaVariableEntity {

	@EmbeddedId
	private SchemaVariableId id;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(nullable = false, columnDefinition = "value_owner")
	private ValueOwner owner;

	@Column(nullable = false)
	private boolean required;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "default_value", columnDefinition = "jsonb")
	private JsonNode defaultValue;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(columnDefinition = "jsonb")
	private JsonNode constraints;

	public SchemaVariableEntity(
			SchemaVariableId id,
			ValueOwner owner,
			boolean required,
			JsonNode defaultValue,
			JsonNode constraints
	) {
		this.id = id;
		this.owner = owner;
		this.required = required;
		this.defaultValue = defaultValue;
		this.constraints = constraints;
	}

}
