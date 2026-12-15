package com.delverlab.server.schema.entity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.model.SchemaStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "schema_versions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SchemaVersionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "template_id", nullable = false, updatable = false)
	private UUID templateId;

	@Column(nullable = false, updatable = false)
	private int version;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(nullable = false, columnDefinition = "schema_status")
	private SchemaStatus status;

	private String hash;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(name = "expected_levels", columnDefinition = "text[]")
	private List<String> expectedLevels;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "published_at")
	private Instant publishedAt;

	public SchemaVersionEntity(UUID templateId, int version, List<String> expectedLevels) {
		this.templateId = templateId;
		this.version = version;
		this.status = SchemaStatus.DRAFT;
		this.expectedLevels = expectedLevels;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
		if (status == null) {
			status = SchemaStatus.DRAFT;
		}
	}

}
