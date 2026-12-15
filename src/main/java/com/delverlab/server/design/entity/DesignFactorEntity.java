package com.delverlab.server.design.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "design_factors")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignFactorEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "node_id", nullable = false, updatable = false)
	private UUID nodeId;

	@Column(name = "variable_id", nullable = false, updatable = false)
	private UUID variableId;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private JsonNode levels;

	public DesignFactorEntity(UUID nodeId, UUID variableId, JsonNode levels) {
		this.nodeId = nodeId;
		this.variableId = variableId;
		this.levels = levels;
	}

}
