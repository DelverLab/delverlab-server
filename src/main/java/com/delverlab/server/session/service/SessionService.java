package com.delverlab.server.session.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.delverlab.server.build.dto.BuildResponse;
import com.delverlab.server.build.service.BuildService;
import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.service.DesignService;
import com.delverlab.server.device.service.DeviceService;
import com.delverlab.server.experiment.dto.ExperimentResponse;
import com.delverlab.server.experiment.service.ExperimentService;
import com.delverlab.server.participant.dto.ParticipantResponse;
import com.delverlab.server.participant.service.ParticipantService;
import com.delverlab.server.plan.dto.SessionPlanResponse;
import com.delverlab.server.plan.service.PlanService;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.schema.service.SchemaService;
import com.delverlab.server.session.dto.CreateSessionRequest;
import com.delverlab.server.session.dto.IngestRecordedValueRequest;
import com.delverlab.server.session.dto.IngestResultResponse;
import com.delverlab.server.session.dto.IngestSessionBatchRequest;
import com.delverlab.server.session.dto.IngestSessionEventRequest;
import com.delverlab.server.session.dto.IngestSessionNodeRequest;
import com.delverlab.server.session.dto.LeafRowResponse;
import com.delverlab.server.session.dto.RecordedValueResponse;
import com.delverlab.server.session.dto.SessionEventResponse;
import com.delverlab.server.session.dto.SessionNodeResponse;
import com.delverlab.server.session.dto.SessionResponse;
import com.delverlab.server.session.dto.UpdateSessionRequest;
import com.delverlab.server.session.entity.SessionEntity;
import com.delverlab.server.session.exception.SessionConflictException;
import com.delverlab.server.session.exception.SessionNotFoundException;
import com.delverlab.server.session.exception.SessionValidationException;
import com.delverlab.server.session.mapper.SessionMapper;
import com.delverlab.server.session.model.PlanSource;
import com.delverlab.server.session.repository.SessionJdbcRepository;
import com.delverlab.server.session.repository.SessionRepository;
import com.delverlab.server.variable.model.DataType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class SessionService {

	private static final SecureRandom SEED_GENERATOR = new SecureRandom();

	private final SessionRepository sessionRepository;
	private final SessionJdbcRepository sessionJdbcRepository;
	private final SessionMapper sessionMapper;
	private final SessionEventPublisher eventPublisher;
	private final BuildService buildService;
	private final DesignService designService;
	private final ExperimentService experimentService;
	private final ParticipantService participantService;
	private final DeviceService deviceService;
	private final SchemaService schemaService;
	private final PlanService planService;
	private final ObjectMapper objectMapper;

	@Transactional
	public CreateSessionOutcome create(CreateSessionRequest request) {
		if (request.id() != null) {
			Optional<SessionEntity> existing = sessionRepository.findById(request.id());
			if (existing.isPresent()) {
				return new CreateSessionOutcome(sessionMapper.toResponse(existing.get()), false);
			}
		}

		BuildResponse build = buildService.getById(request.buildId());
		if (request.deviceId() != null) {
			deviceService.requireExists(request.deviceId());
		}

		UUID designVersionId = request.designVersionId();
		DesignVersionResponse design = null;
		UUID conditionId = request.conditionId();
		Long seed = request.seed();
		JsonNode frozenPlan = normalizeJsonNull(request.plan());

		if (request.planSource() == PlanSource.BUILD) {
			if (designVersionId != null || conditionId != null) {
				throw new SessionValidationException(
						"Build-owned sessions cannot specify designVersionId or conditionId");
			}
		} else {
			if (designVersionId == null && request.experimentId() != null) {
				ExperimentResponse experiment = experimentService.getById(request.experimentId());
				designVersionId = experiment.activeDesignVersionId();
				if (designVersionId == null) {
					throw new SessionConflictException(
							"No active design version",
							"Experiment has no active design version; lock and activate a design or pass designVersionId");
				}
			}
			if (designVersionId == null) {
				throw new SessionValidationException(
						"designVersionId (or experimentId with an active design) is required for planSource '"
								+ request.planSource().value() + "'");
			}

			design = designService.getById(designVersionId);
			if (!design.schemaVersionId().equals(build.schemaVersionId())) {
				throw new SessionConflictException(
						"Incompatible build and design",
						"Build schemaVersionId does not match design schemaVersionId");
			}

			if (conditionId != null) {
				UUID requestedCondId = conditionId;
				boolean validCondition = design.conditions().stream()
						.anyMatch(c -> c.id().equals(requestedCondId));
				if (!validCondition) {
					throw new SessionValidationException("Condition does not belong to this design version");
				}
			} else if (!design.conditions().isEmpty()) {
				conditionId = assignBalancedCondition(design);
			}

			if (frozenPlan == null && (request.planSource() == PlanSource.LIVE || request.planSource() == PlanSource.TICKET)) {
				if (seed == null) {
					seed = SEED_GENERATOR.nextLong();
				}
				int participantIndex = (int) sessionRepository.countByDesignVersionId(design.id());
				SessionPlanResponse generated = planService.generate(design.id(), conditionId, seed, participantIndex);
				frozenPlan = objectMapper.valueToTree(generated);
			}
		}

		if (request.participantId() != null) {
			ParticipantResponse participant = participantService.getById(request.participantId());
			if (design != null && !participant.experimentId().equals(design.experimentId())) {
				throw new SessionValidationException("Participant does not belong to the design's experiment");
			}
		}

		UUID sessionId = request.id() != null ? request.id() : UUID.randomUUID();
		SessionEntity entity = new SessionEntity(
				sessionId,
				build.id(),
				designVersionId,
				conditionId,
				request.participantId(),
				request.deviceId(),
				request.planSource(),
				seed,
				frozenPlan,
				request.startedAt(),
				request.endedAt()
		);
		SessionResponse response = sessionMapper.toResponse(sessionRepository.save(entity));
		eventPublisher.publish("session.created", response.id(), Map.of(
				"planSource", response.planSource().value(),
				"buildId", response.buildId().toString()
		));
		return new CreateSessionOutcome(response, true);
	}

	@Transactional(readOnly = true)
	public List<SessionResponse> list(UUID designVersionId, UUID buildId, UUID participantId, UUID deviceId) {
		if (designVersionId == null && buildId == null && participantId == null && deviceId == null) {
			return sessionRepository.findAllByOrderBySyncedAtDesc().stream()
					.map(sessionMapper::toResponse)
					.toList();
		}
		List<UUID> ids = sessionJdbcRepository.findSessionIdsByFilters(designVersionId, buildId, participantId, deviceId);
		if (ids.isEmpty()) {
			return List.of();
		}
		Map<UUID, SessionEntity> byId = sessionRepository.findAllById(ids).stream()
				.collect(Collectors.toMap(SessionEntity::getId, Function.identity()));
		List<SessionResponse> ordered = new ArrayList<>(ids.size());
		for (UUID id : ids) {
			SessionEntity entity = byId.get(id);
			if (entity != null) {
				ordered.add(sessionMapper.toResponse(entity));
			}
		}
		return ordered;
	}

	@Transactional(readOnly = true)
	public SessionResponse getById(UUID id) {
		return sessionMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional(readOnly = true)
	public void requireExists(UUID id) {
		if (!sessionRepository.existsById(id)) {
			throw new SessionNotFoundException(id);
		}
	}

	@Transactional(readOnly = true)
	public void requireNodeBelongsToSession(UUID sessionId, UUID sessionNodeId) {
		requireExists(sessionId);
		if (!sessionJdbcRepository.nodeBelongsToSession(sessionId, sessionNodeId)) {
			throw new SessionValidationException("Session node '" + sessionNodeId + "' does not belong to session '" + sessionId + "'");
		}
	}

	@Transactional
	public SessionResponse update(UUID id, UpdateSessionRequest request) {
		SessionEntity entity = findEntityOrThrow(id);
		if (request.startedAt() != null) {
			entity.setStartedAt(request.startedAt());
		}
		if (request.endedAt() != null) {
			entity.setEndedAt(request.endedAt());
		}
		entity.setSyncedAt(Instant.now());
		SessionResponse response = sessionMapper.toResponse(sessionRepository.save(entity));
		eventPublisher.publish("session.updated", response.id(), Map.of(
				"ended", response.endedAt() != null
		));
		return response;
	}

	@Transactional
	public IngestResultResponse ingestNodes(UUID sessionId, List<IngestSessionNodeRequest> nodes) {
		SessionEntity session = findEntityOrThrow(sessionId);
		int inserted = doIngestNodes(sessionId, nodes);
		session.setSyncedAt(Instant.now());
		sessionRepository.save(session);
		eventPublisher.publish("session.ingested", sessionId, Map.of("nodesInserted", inserted));
		return new IngestResultResponse(inserted, 0, 0);
	}

	@Transactional(readOnly = true)
	public List<SessionNodeResponse> listNodes(UUID sessionId) {
		requireExists(sessionId);
		return sessionJdbcRepository.findNodesBySessionId(sessionId);
	}

	@Transactional
	public IngestResultResponse ingestValues(UUID sessionId, List<IngestRecordedValueRequest> values) {
		SessionEntity session = findEntityOrThrow(sessionId);
		int inserted = doIngestValues(session, values);
		session.setSyncedAt(Instant.now());
		sessionRepository.save(session);
		eventPublisher.publish("session.ingested", sessionId, Map.of("valuesInserted", inserted));
		return new IngestResultResponse(0, inserted, 0);
	}

	@Transactional(readOnly = true)
	public List<RecordedValueResponse> listValues(UUID sessionId) {
		requireExists(sessionId);
		return sessionJdbcRepository.findRecordedValuesBySessionId(sessionId);
	}

	@Transactional
	public IngestResultResponse ingestEvents(UUID sessionId, List<IngestSessionEventRequest> events) {
		SessionEntity session = findEntityOrThrow(sessionId);
		int inserted = doIngestEvents(sessionId, events);
		session.setSyncedAt(Instant.now());
		sessionRepository.save(session);
		eventPublisher.publish("session.ingested", sessionId, Map.of("eventsInserted", inserted));
		return new IngestResultResponse(0, 0, inserted);
	}

	@Transactional(readOnly = true)
	public List<SessionEventResponse> listEvents(UUID sessionId) {
		requireExists(sessionId);
		return sessionJdbcRepository.findEventsBySessionId(sessionId);
	}

	@Transactional
	public IngestResultResponse ingestBatch(UUID sessionId, IngestSessionBatchRequest request) {
		SessionEntity session = findEntityOrThrow(sessionId);
		int nodesInserted = request.nodes() != null && !request.nodes().isEmpty()
				? doIngestNodes(sessionId, request.nodes()) : 0;
		int valuesInserted = request.values() != null && !request.values().isEmpty()
				? doIngestValues(session, request.values()) : 0;
		int eventsInserted = request.events() != null && !request.events().isEmpty()
				? doIngestEvents(sessionId, request.events()) : 0;
		if (request.startedAt() != null) {
			session.setStartedAt(request.startedAt());
		}
		if (request.endedAt() != null) {
			session.setEndedAt(request.endedAt());
		}
		session.setSyncedAt(Instant.now());
		sessionRepository.save(session);
		eventPublisher.publish("session.ingested", sessionId, Map.of(
				"nodesInserted", nodesInserted,
				"valuesInserted", valuesInserted,
				"eventsInserted", eventsInserted
		));
		return new IngestResultResponse(nodesInserted, valuesInserted, eventsInserted);
	}

	@Transactional(readOnly = true)
	public List<LeafRowResponse> getLeafRows(UUID experimentId, UUID designVersionId, UUID sessionId) {
		return sessionJdbcRepository.findLeafRows(experimentId, designVersionId, sessionId);
	}

	public SseEmitter subscribeLiveStatus() {
		return eventPublisher.subscribe();
	}

	private UUID assignBalancedCondition(DesignVersionResponse design) {
		Map<UUID, Long> counts = sessionJdbcRepository.countSessionsByCondition(design.id());
		return design.conditions().stream()
				.min(Comparator.comparingDouble((ConditionResponse c) -> {
					long count = counts.getOrDefault(c.id(), 0L);
					return c.targetCount() != null && c.targetCount() > 0
							? (double) count / c.targetCount()
							: (double) count;
				}).thenComparingLong((ConditionResponse c) -> counts.getOrDefault(c.id(), 0L))
						.thenComparing(ConditionResponse::key))
				.map(ConditionResponse::id)
				.orElse(null);
	}

	private int doIngestNodes(UUID sessionId, List<IngestSessionNodeRequest> nodes) {
		Set<UUID> knownIds = new HashSet<>(sessionJdbcRepository.findNodeIdsForSession(sessionId));
		List<IngestSessionNodeRequest> remaining = new ArrayList<>(nodes);
		int inserted = 0;
		while (!remaining.isEmpty()) {
			List<IngestSessionNodeRequest> nextRound = new ArrayList<>();
			boolean progressed = false;
			for (IngestSessionNodeRequest node : remaining) {
				if (node.parentId() == null || knownIds.contains(node.parentId())) {
					inserted += sessionJdbcRepository.insertNodeIgnoreConflict(
							node.id(),
							sessionId,
							node.parentId(),
							node.designNodeId(),
							node.levelName().trim(),
							blankToNull(node.name()),
							node.position(),
							node.startedAt(),
							node.endedAt()
					);
					knownIds.add(node.id());
					progressed = true;
				} else {
					nextRound.add(node);
				}
			}
			if (!progressed) {
				throw new SessionValidationException(
						"Session node batch contains unknown or cyclic parentId references");
			}
			remaining = nextRound;
		}
		return inserted;
	}

	private int doIngestValues(SessionEntity session, List<IngestRecordedValueRequest> values) {
		Set<UUID> validNodeIds = sessionJdbcRepository.findNodeIdsForSession(session.getId());
		BuildResponse build = buildService.getById(session.getBuildId());
		SchemaVersionResponse schema = schemaService.getById(build.schemaVersionId());
		Map<UUID, SchemaVariableResponse> varsById = new HashMap<>();
		for (SchemaVariableResponse sv : schema.variables()) {
			varsById.put(sv.variableId(), sv);
		}

		int inserted = 0;
		for (IngestRecordedValueRequest req : values) {
			if (!validNodeIds.contains(req.sessionNodeId())) {
				throw new SessionValidationException(
						"Session node '" + req.sessionNodeId() + "' does not belong to session '" + session.getId() + "'");
			}
			SchemaVariableResponse sv = varsById.get(req.variableId());
			if (sv == null) {
				throw new SessionValidationException(
						"Variable '" + req.variableId() + "' does not belong to the build's schema version");
			}
			if (req.value() == null || req.value().isNull()) {
				throw new SessionValidationException("Recorded value cannot be null");
			}
			JsonNode effectiveConstraints = (sv.owner() == ValueOwner.SERVER || sv.dataType() == DataType.ENUM)
					? sv.constraints() : null;
			schemaService.validateValue(sv.dataType(), req.value(), effectiveConstraints);
			if (req.plannedValue() != null && !req.plannedValue().isNull()) {
				schemaService.validateValue(sv.dataType(), req.plannedValue(), effectiveConstraints);
			}
			inserted += sessionJdbcRepository.insertRecordedValueIgnoreConflict(
					req.sessionNodeId(),
					req.variableId(),
					req.value(),
					req.source(),
					req.plannedValue(),
					req.recordedAt()
			);
		}
		return inserted;
	}

	private int doIngestEvents(UUID sessionId, List<IngestSessionEventRequest> events) {
		Set<UUID> validNodeIds = sessionJdbcRepository.findNodeIdsForSession(sessionId);
		int inserted = 0;
		for (IngestSessionEventRequest req : events) {
			if (!validNodeIds.contains(req.sessionNodeId())) {
				throw new SessionValidationException(
						"Session node '" + req.sessionNodeId() + "' does not belong to session '" + sessionId + "'");
			}
			inserted += sessionJdbcRepository.insertEventIgnoreConflict(
					req.id(),
					req.sessionNodeId(),
					req.kind().trim(),
					req.data(),
					req.at()
			);
		}
		return inserted;
	}

	private SessionEntity findEntityOrThrow(UUID id) {
		return sessionRepository.findById(id)
				.orElseThrow(() -> new SessionNotFoundException(id));
	}

	private static JsonNode normalizeJsonNull(JsonNode node) {
		return (node == null || node.isNull()) ? null : node;
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	public record CreateSessionOutcome(SessionResponse session, boolean created) {
	}

}
