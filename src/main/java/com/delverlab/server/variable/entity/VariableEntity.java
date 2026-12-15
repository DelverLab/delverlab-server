package com.delverlab.server.variable.entity;

import java.util.UUID;

import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "variables")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VariableEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "template_id", nullable = false, updatable = false)
	private UUID templateId;

	@Column(nullable = false, updatable = false)
	private String key;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(nullable = false, updatable = false, columnDefinition = "variable_kind")
	private VariableKind kind;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "data_type", nullable = false, updatable = false, columnDefinition = "data_type")
	private DataType dataType;

	@Column(updatable = false)
	private String unit;

	private String label;

	private String description;

	@Column(name = "replaces_variable_id", updatable = false)
	private UUID replacesVariableId;

	public VariableEntity(
			UUID templateId,
			String key,
			VariableKind kind,
			DataType dataType,
			String unit,
			String label,
			String description,
			UUID replacesVariableId
	) {
		this.templateId = templateId;
		this.key = key;
		this.kind = kind;
		this.dataType = dataType;
		this.unit = unit;
		this.label = label;
		this.description = description;
		this.replacesVariableId = replacesVariableId;
	}

}
