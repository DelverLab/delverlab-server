package com.delverlab.server.design.entity;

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
@Table(name = "design_versions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DesignVersionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "experiment_id", nullable = false, updatable = false)
	private UUID experimentId;

	@Column(nullable = false, updatable = false)
	private int version;

	@Column(name = "schema_version_id", nullable = false, updatable = false)
	private UUID schemaVersionId;

	@Column(name = "based_on_id", updatable = false)
	private UUID basedOnId;

	@Column(nullable = false)
	private boolean locked;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public DesignVersionEntity(UUID experimentId, int version, UUID schemaVersionId, UUID basedOnId) {
		this.experimentId = experimentId;
		this.version = version;
		this.schemaVersionId = schemaVersionId;
		this.basedOnId = basedOnId;
		this.locked = false;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

}
