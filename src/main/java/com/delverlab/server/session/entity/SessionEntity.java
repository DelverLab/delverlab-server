package com.delverlab.server.session.entity;

import java.time.Instant;
import java.util.UUID;

import com.delverlab.server.session.model.PlanSource;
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
import tools.jackson.databind.JsonNode;

@Entity
@Table(name = "sessions")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SessionEntity {

	@Id
	private UUID id;

	@Column(name = "build_id", nullable = false, updatable = false)
	private UUID buildId;

	@Column(name = "design_version_id", updatable = false)
	private UUID designVersionId;

	@Column(name = "condition_id", updatable = false)
	private UUID conditionId;

	@Column(name = "participant_id", updatable = false)
	private UUID participantId;

	@Column(name = "device_id", updatable = false)
	private UUID deviceId;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "plan_source", nullable = false, updatable = false, columnDefinition = "plan_source")
	private PlanSource planSource;

	@Column(updatable = false)
	private Long seed;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(columnDefinition = "jsonb")
	private JsonNode plan;

	@Column(name = "started_at")
	private Instant startedAt;

	@Column(name = "ended_at")
	private Instant endedAt;

	@Column(name = "synced_at", nullable = false)
	private Instant syncedAt;

	public SessionEntity(
			UUID id,
			UUID buildId,
			UUID designVersionId,
			UUID conditionId,
			UUID participantId,
			UUID deviceId,
			PlanSource planSource,
			Long seed,
			JsonNode plan,
			Instant startedAt,
			Instant endedAt
	) {
		this.id = id;
		this.buildId = buildId;
		this.designVersionId = designVersionId;
		this.conditionId = conditionId;
		this.participantId = participantId;
		this.deviceId = deviceId;
		this.planSource = planSource;
		this.seed = seed;
		this.plan = plan;
		this.startedAt = startedAt;
		this.endedAt = endedAt;
		this.syncedAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (syncedAt == null) {
			syncedAt = Instant.now();
		}
	}

}
