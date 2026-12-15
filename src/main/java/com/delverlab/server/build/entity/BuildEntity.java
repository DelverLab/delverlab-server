package com.delverlab.server.build.entity;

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
@Table(name = "builds")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BuildEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "template_id", nullable = false, updatable = false)
	private UUID templateId;

	@Column(name = "schema_version_id", nullable = false, updatable = false)
	private UUID schemaVersionId;

	@Column(nullable = false, updatable = false)
	private String version;

	@Column(updatable = false)
	private String platform;

	@Column(name = "uploaded_at", nullable = false, updatable = false)
	private Instant uploadedAt;

	public BuildEntity(UUID templateId, UUID schemaVersionId, String version, String platform) {
		this.templateId = templateId;
		this.schemaVersionId = schemaVersionId;
		this.version = version;
		this.platform = platform;
		this.uploadedAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (uploadedAt == null) {
			uploadedAt = Instant.now();
		}
	}

}
