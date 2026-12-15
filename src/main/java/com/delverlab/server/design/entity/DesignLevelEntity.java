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

@Entity
@Table(name = "design_levels")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignLevelEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "design_version_id", nullable = false, updatable = false)
	private UUID designVersionId;

	@Column(nullable = false)
	private int depth;

	@Column(nullable = false)
	private String name;

	public DesignLevelEntity(UUID designVersionId, int depth, String name) {
		this.designVersionId = designVersionId;
		this.depth = depth;
		this.name = name;
	}

}
