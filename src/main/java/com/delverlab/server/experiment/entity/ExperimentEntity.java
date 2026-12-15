package com.delverlab.server.experiment.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "experiments")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExperimentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "template_id", nullable = false, updatable = false)
	private UUID templateId;

	@Column(nullable = false)
	private String name;

	@Column(name = "active_design_version_id")
	private UUID activeDesignVersionId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public ExperimentEntity(UUID templateId, String name) {
		this.templateId = templateId;
		this.name = name;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

}
