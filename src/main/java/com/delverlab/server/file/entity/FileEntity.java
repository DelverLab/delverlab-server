package com.delverlab.server.file.entity;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.file.model.FileStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "files")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FileEntity {

	@Id
	private UUID id;

	@Column(name = "session_id", nullable = false, updatable = false)
	private UUID sessionId;

	@Column(name = "session_node_id", updatable = false)
	private UUID sessionNodeId;

	@Column(nullable = false, updatable = false)
	private String kind;

	@Column(nullable = false, updatable = false)
	private String name;

	@Column(name = "storage_key", nullable = false, unique = true, updatable = false)
	private String storageKey;

	@Column(name = "content_type")
	private String contentType;

	@Column(name = "size_bytes")
	private Long sizeBytes;

	@Column(nullable = false, updatable = false)
	private String sha256;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(nullable = false, columnDefinition = "file_status")
	private FileStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public FileEntity(
			UUID id,
			UUID sessionId,
			UUID sessionNodeId,
			String kind,
			String name,
			String storageKey,
			String contentType,
			Long sizeBytes,
			String sha256
	) {
		this.id = id;
		this.sessionId = sessionId;
		this.sessionNodeId = sessionNodeId;
		this.kind = kind;
		this.name = name;
		this.storageKey = storageKey;
		this.contentType = contentType;
		this.sizeBytes = sizeBytes;
		this.sha256 = sha256;
		this.status = FileStatus.PENDING;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
		if (status == null) {
			status = FileStatus.PENDING;
		}
	}

}
