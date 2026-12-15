package com.delverlab.server.schema.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.delverlab.server.schema.dto.CreateSchemaVersionRequest;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.dto.SchemaVersionSummaryResponse;
import com.delverlab.server.schema.dto.UpdateSchemaVersionRequest;
import com.delverlab.server.schema.dto.UpsertSchemaVariableRequest;
import com.delverlab.server.schema.entity.SchemaVariableEntity;
import com.delverlab.server.schema.entity.SchemaVariableId;
import com.delverlab.server.schema.entity.SchemaVersionEntity;
import com.delverlab.server.schema.exception.SchemaValidationException;
import com.delverlab.server.schema.exception.SchemaVariableNotFoundException;
import com.delverlab.server.schema.exception.SchemaVersionImmutableException;
import com.delverlab.server.schema.exception.SchemaVersionNotFoundException;
import com.delverlab.server.schema.mapper.SchemaMapper;
import com.delverlab.server.schema.model.SchemaStatus;
import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.schema.repository.SchemaVariableRepository;
import com.delverlab.server.schema.repository.SchemaVersionRepository;
import com.delverlab.server.template.service.TemplateService;
import com.delverlab.server.variable.dto.VariableResponse;
import com.delverlab.server.variable.service.VariableService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class SchemaService {

	private static final Comparator<SchemaVariableResponse> VARIABLE_ORDER =
			Comparator.comparing((SchemaVariableResponse v) -> v.kind().value())
					.thenComparing(SchemaVariableResponse::key);

	private final SchemaVersionRepository schemaVersionRepository;
	private final SchemaVariableRepository schemaVariableRepository;
	private final SchemaMapper schemaMapper;
	private final SchemaValueValidator valueValidator;
	private final SchemaHashCalculator hashCalculator;
	private final TemplateService templateService;
	private final VariableService variableService;

	@Transactional
	public SchemaVersionResponse create(UUID templateId, CreateSchemaVersionRequest request) {
		templateService.requireExists(templateId);
		SchemaVersionEntity base = null;
		if (request != null && request.basedOnSchemaVersionId() != null) {
			base = findVersionOrThrow(request.basedOnSchemaVersionId());
			if (!base.getTemplateId().equals(templateId)) {
				throw new SchemaValidationException(
						"Base schema version must belong to the same template");
			}
		}

		List<String> requestedLevels = request == null ? null : request.expectedLevels();
		List<String> expectedLevels = requestedLevels != null
				? normalizeExpectedLevels(requestedLevels)
				: (base != null && base.getExpectedLevels() != null ? List.copyOf(base.getExpectedLevels()) : null);

		int nextVersion = schemaVersionRepository.findMaxVersionByTemplateId(templateId) + 1;
		SchemaVersionEntity created = schemaVersionRepository.save(
				new SchemaVersionEntity(templateId, nextVersion, expectedLevels));

		if (base != null) {
			List<SchemaVariableEntity> baseVars = schemaVariableRepository.findByIdSchemaVersionId(base.getId());
			List<SchemaVariableEntity> copies = baseVars.stream()
					.map(v -> new SchemaVariableEntity(
							new SchemaVariableId(created.getId(), v.getId().getVariableId()),
							v.getOwner(),
							v.isRequired(),
							v.getDefaultValue(),
							v.getConstraints()
					))
					.toList();
			schemaVariableRepository.saveAll(copies);
		}

		return toFullResponse(created);
	}

	@Transactional(readOnly = true)
	public List<SchemaVersionSummaryResponse> listByTemplate(UUID templateId) {
		templateService.requireExists(templateId);
		return schemaVersionRepository.findByTemplateIdOrderByVersionAsc(templateId).stream()
				.map(schemaMapper::toSummaryResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public SchemaVersionResponse getById(UUID schemaVersionId) {
		return toFullResponse(findVersionOrThrow(schemaVersionId));
	}

	@Transactional(readOnly = true)
	public SchemaVersionSummaryResponse getSummaryById(UUID schemaVersionId) {
		return schemaMapper.toSummaryResponse(findVersionOrThrow(schemaVersionId));
	}

	public void validateValue(com.delverlab.server.variable.model.DataType dataType, JsonNode value, JsonNode constraints) {
		valueValidator.validateValue(dataType, value, constraints);
	}

	@Transactional
	public SchemaVersionResponse update(UUID schemaVersionId, UpdateSchemaVersionRequest request) {
		SchemaVersionEntity entity = findVersionOrThrow(schemaVersionId);
		requireDraft(entity);
		entity.setExpectedLevels(normalizeExpectedLevels(request.expectedLevels()));
		SchemaVersionEntity saved = schemaVersionRepository.save(entity);
		return toFullResponse(saved);
	}

	@Transactional
	public SchemaVariableResponse upsertVariable(
			UUID schemaVersionId,
			UUID variableId,
			UpsertSchemaVariableRequest request
	) {
		SchemaVersionEntity schemaVersion = findVersionOrThrow(schemaVersionId);
		requireDraft(schemaVersion);
		VariableResponse variable = variableService.getById(variableId);
		if (!variable.templateId().equals(schemaVersion.getTemplateId())) {
			throw new SchemaValidationException("Variable does not belong to this schema's template");
		}

		ValueOwner owner = request.owner() != null ? request.owner() : ValueOwner.SERVER;
		boolean required = Boolean.TRUE.equals(request.required());
		JsonNode constraints = normalizeJsonNull(request.constraints());
		JsonNode defaultValue = normalizeJsonNull(request.defaultValue());

		valueValidator.validateConstraints(variable.dataType(), constraints);
		valueValidator.validateValue(variable.dataType(), defaultValue, constraints);

		SchemaVariableId id = new SchemaVariableId(schemaVersionId, variableId);
		SchemaVariableEntity entity = schemaVariableRepository.findById(id)
				.map(existing -> {
					existing.setOwner(owner);
					existing.setRequired(required);
					existing.setDefaultValue(defaultValue);
					existing.setConstraints(constraints);
					return existing;
				})
				.orElseGet(() -> new SchemaVariableEntity(id, owner, required, defaultValue, constraints));

		SchemaVariableEntity saved = schemaVariableRepository.save(entity);
		return schemaMapper.toVariableResponse(saved, variable);
	}

	@Transactional
	public void removeVariable(UUID schemaVersionId, UUID variableId) {
		SchemaVersionEntity schemaVersion = findVersionOrThrow(schemaVersionId);
		requireDraft(schemaVersion);
		SchemaVariableId id = new SchemaVariableId(schemaVersionId, variableId);
		if (!schemaVariableRepository.existsById(id)) {
			throw new SchemaVariableNotFoundException(schemaVersionId, variableId);
		}
		schemaVariableRepository.deleteById(id);
	}

	@Transactional
	public SchemaVersionResponse publish(UUID schemaVersionId) {
		SchemaVersionEntity schemaVersion = findVersionOrThrow(schemaVersionId);
		requireDraft(schemaVersion);

		List<SchemaVariableResponse> variables = loadEnrichedVariables(schemaVersionId);
		for (SchemaVariableResponse variable : variables) {
			valueValidator.validateConstraints(variable.dataType(), variable.constraints());
			valueValidator.validateValue(variable.dataType(), variable.defaultValue(), variable.constraints());
		}

		schemaVersion.setHash(hashCalculator.computeHash(schemaVersion, variables));
		schemaVersion.setStatus(SchemaStatus.PUBLISHED);
		schemaVersion.setPublishedAt(Instant.now());
		SchemaVersionEntity saved = schemaVersionRepository.save(schemaVersion);
		return schemaMapper.toResponse(saved, variables);
	}

	private SchemaVersionResponse toFullResponse(SchemaVersionEntity entity) {
		return schemaMapper.toResponse(entity, loadEnrichedVariables(entity.getId()));
	}

	private List<SchemaVariableResponse> loadEnrichedVariables(UUID schemaVersionId) {
		List<SchemaVariableEntity> entries = schemaVariableRepository.findByIdSchemaVersionId(schemaVersionId);
		if (entries.isEmpty()) {
			return List.of();
		}
		List<UUID> variableIds = entries.stream().map(e -> e.getId().getVariableId()).toList();
		Map<UUID, VariableResponse> variablesById = variableService.getByIds(variableIds);
		return entries.stream()
				.map(entry -> {
					UUID varId = entry.getId().getVariableId();
					VariableResponse variable = variablesById.get(varId);
					if (variable == null) {
						throw new IllegalStateException("Missing variable metadata for " + varId);
					}
					return schemaMapper.toVariableResponse(entry, variable);
				})
				.sorted(VARIABLE_ORDER)
				.toList();
	}

	private SchemaVersionEntity findVersionOrThrow(UUID id) {
		return schemaVersionRepository.findById(id)
				.orElseThrow(() -> new SchemaVersionNotFoundException(id));
	}

	private static void requireDraft(SchemaVersionEntity entity) {
		if (entity.getStatus() == SchemaStatus.PUBLISHED) {
			throw new SchemaVersionImmutableException(entity.getId());
		}
	}

	private static List<String> normalizeExpectedLevels(List<String> levels) {
		if (levels == null) {
			return null;
		}
		if (levels.isEmpty()) {
			throw new SchemaValidationException(
					"expectedLevels must be null or contain at least one level name");
		}
		List<String> normalized = new ArrayList<>(levels.size());
		Set<String> seen = new HashSet<>();
		for (String level : levels) {
			if (level == null || level.isBlank()) {
				throw new SchemaValidationException("expectedLevels cannot contain blank values");
			}
			String trimmed = level.trim();
			if (!seen.add(trimmed)) {
				throw new SchemaValidationException("Duplicate level in expectedLevels: '" + trimmed + "'");
			}
			normalized.add(trimmed);
		}
		return normalized;
	}

	private static JsonNode normalizeJsonNull(JsonNode node) {
		return (node == null || node.isNull()) ? null : node;
	}

}
