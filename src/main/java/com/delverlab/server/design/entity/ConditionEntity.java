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
@Table(name = "conditions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConditionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "design_version_id", nullable = false, updatable = false)
	private UUID designVersionId;

	@Column(nullable = false)
	private String key;

	@Column(name = "target_count")
	private Integer targetCount;

	public ConditionEntity(UUID designVersionId, String key, Integer targetCount) {
		this.designVersionId = designVersionId;
		this.key = key;
		this.targetCount = targetCount;
	}

}
