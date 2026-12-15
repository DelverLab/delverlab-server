package com.delverlab.server.design.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.CreateConditionRequest;
import com.delverlab.server.design.dto.CreateDesignLevelRequest;
import com.delverlab.server.design.dto.CreateDesignNodeRequest;
import com.delverlab.server.design.dto.CreateDesignVersionRequest;
import com.delverlab.server.design.dto.DesignFactorResponse;
import com.delverlab.server.design.dto.DesignLevelResponse;
import com.delverlab.server.design.dto.DesignNodeResponse;
import com.delverlab.server.design.dto.DesignValueResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.dto.DesignVersionSummaryResponse;
import com.delverlab.server.design.dto.EffectiveValueResponse;
import com.delverlab.server.design.dto.UpdateConditionRequest;
import com.delverlab.server.design.dto.UpdateDesignNodeRequest;
import com.delverlab.server.design.dto.UpsertDesignFactorRequest;
import com.delverlab.server.design.dto.UpsertDesignValueRequest;
import com.delverlab.server.design.entity.ConditionEntity;
import com.delverlab.server.design.entity.DesignFactorEntity;
import com.delverlab.server.design.entity.DesignLevelEntity;
import com.delverlab.server.design.entity.DesignNodeEntity;
import com.delverlab.server.design.entity.DesignValueEntity;
import com.delverlab.server.design.entity.DesignVersionEntity;
import com.delverlab.server.design.exception.DesignConflictException;
import com.delverlab.server.design.exception.DesignResourceNotFoundException;
import com.delverlab.server.design.exception.DesignValidationException;
import com.delverlab.server.design.exception.DesignVersionLockedException;
import com.delverlab.server.design.exception.DesignVersionNotFoundException;
import com.delverlab.server.design.mapper.DesignMapper;
import com.delverlab.server.design.model.NodeControl;
import com.delverlab.server.design.model.Ordering;
import com.delverlab.server.design.repository.ConditionRepository;
import com.delverlab.server.design.repository.DesignFactorRepository;
import com.delverlab.server.design.repository.DesignJdbcRepository;
import com.delverlab.server.design.repository.DesignLevelRepository;
import com.delverlab.server.design.repository.DesignNodeRepository;
import com.delverlab.server.design.repository.DesignValueRepository;
import com.delverlab.server.design.repository.DesignVersionRepository;
import com.delverlab.server.experiment.dto.ExperimentResponse;
import com.delverlab.server.experiment.service.ExperimentService;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.model.SchemaStatus;
import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.schema.service.SchemaService;
import com.delverlab.server.variable.model.VariableKind;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

@Service
@RequiredArgsConstructor
public class DesignService {

	private final DesignVersionRepository designVersionRepository;
	private final DesignLevelRepository designLevelRepository;
	private final ConditionRepository conditionRepository;
	private final DesignNodeRepository designNodeRepository;
	private final DesignValueRepository designValueRepository;
	private final DesignFactorRepository designFactorRepository;
	private final DesignJdbcRepository designJdbcRepository;
	private final DesignMapper designMapper;
	private final ExperimentService experimentService;
	private final SchemaService schemaService;

	@Transactional
	public DesignVersionResponse create(UUID experimentId, CreateDesignVersionRequest request) {
		ExperimentResponse experiment = experimentService.getById(experimentId);
		DesignVersionEntity base = null;
		if (request != null && request.basedOnId() != null) {
			base = findVersionOrThrow(request.basedOnId());
			if (!base.getExperimentId().equals(experimentId)) {
				throw new DesignValidationException("Base design version must belong to the same experiment");
			}
		}

		UUID schemaVersionId = request != null && request.schemaVersionId() != null
				? request.schemaVersionId()
				: (base != null ? base.getSchemaVersionId() : null);
		if (schemaVersionId == null) {
			throw new DesignValidationException("schemaVersionId is required when basedOnId is not provided");
		}

		SchemaVersionResponse schema = schemaService.getById(schemaVersionId);
		if (!schema.templateId().equals(experiment.templateId())) {
			throw new DesignValidationException("Schema version does not belong to the experiment's template");
		}
		if (schema.status() != SchemaStatus.PUBLISHED) {
			throw new DesignConflictException(
					"Schema version is not published",
					"Design versions can only target a published schema version");
		}

		int nextVersion = designVersionRepository.findMaxVersionByExperimentId(experimentId) + 1;
		DesignVersionEntity created = designVersionRepository.save(
				new DesignVersionEntity(experimentId, nextVersion, schemaVersionId, base == null ? null : base.getId()));

		if (base != null) {
			cloneDesignContent(base.getId(), created.getId(), schema);
		}
		return toFullResponse(created);
	}

	@Transactional(readOnly = true)
	public List<DesignVersionSummaryResponse> listByExperiment(UUID experimentId) {
		experimentService.requireExists(experimentId);
		return designVersionRepository.findByExperimentIdOrderByVersionAsc(experimentId).stream()
				.map(designMapper::toSummaryResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public DesignVersionResponse getById(UUID designVersionId) {
		return toFullResponse(findVersionOrThrow(designVersionId));
	}

	@Transactional(readOnly = true)
	public DesignVersionSummaryResponse getSummaryById(UUID designVersionId) {
		return designMapper.toSummaryResponse(findVersionOrThrow(designVersionId));
	}

	@Transactional
	public DesignLevelResponse addLevel(UUID designVersionId, CreateDesignLevelRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		String name = request.name().trim();
		if (designLevelRepository.existsByDesignVersionIdAndDepth(designVersionId, request.depth())) {
			throw new DesignConflictException("Duplicate level depth",
					"Level depth " + request.depth() + " already exists in this design version");
		}
		if (designLevelRepository.existsByDesignVersionIdAndName(designVersionId, name)) {
			throw new DesignConflictException("Duplicate level name",
					"Level name '" + name + "' already exists in this design version");
		}
		DesignLevelEntity saved = designLevelRepository.save(
				new DesignLevelEntity(designVersionId, request.depth(), name));
		return designMapper.toLevelResponse(saved);
	}

	@Transactional
	public void deleteLevel(UUID designVersionId, UUID levelId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignLevelEntity level = findLevelInDesign(designVersionId, levelId);
		if (designNodeRepository.existsByLevelId(levelId)) {
			throw new DesignConflictException("Level in use",
					"Cannot delete level while design nodes reference it");
		}
		designLevelRepository.delete(level);
	}

	@Transactional
	public ConditionResponse addCondition(UUID designVersionId, CreateConditionRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		String key = request.key().trim();
		if (conditionRepository.existsByDesignVersionIdAndKey(designVersionId, key)) {
			throw new DesignConflictException("Duplicate condition key",
					"Condition '" + key + "' already exists in this design version");
		}
		ConditionEntity saved = conditionRepository.save(
				new ConditionEntity(designVersionId, key, request.targetCount()));
		return designMapper.toConditionResponse(saved);
	}

	@Transactional
	public ConditionResponse updateCondition(
			UUID designVersionId, UUID conditionId, UpdateConditionRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		ConditionEntity condition = findConditionInDesign(designVersionId, conditionId);
		condition.setTargetCount(request.targetCount());
		return designMapper.toConditionResponse(conditionRepository.save(condition));
	}

	@Transactional
	public void deleteCondition(UUID designVersionId, UUID conditionId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		ConditionEntity condition = findConditionInDesign(designVersionId, conditionId);
		conditionRepository.delete(condition);
	}

	@Transactional
	public DesignNodeResponse addNode(UUID designVersionId, CreateDesignNodeRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignLevelEntity level = findLevelInDesign(designVersionId, request.levelId());

		if (request.parentId() == null) {
			if (level.getDepth() != 0) {
				throw new DesignValidationException("Root nodes must belong to level depth 0");
			}
		} else {
			DesignNodeEntity parent = findNodeInDesign(designVersionId, request.parentId());
			DesignLevelEntity parentLevel = findLevelInDesign(designVersionId, parent.getLevelId());
			if (level.getDepth() != parentLevel.getDepth() + 1) {
				throw new DesignValidationException(
						"Child node level depth (" + level.getDepth()
								+ ") must equal parent level depth + 1 (" + (parentLevel.getDepth() + 1) + ")");
			}
		}

		int position = request.position() != null ? request.position() : 0;
		NodeControl control = request.control() != null ? request.control() : NodeControl.SERVER;
		Ordering ordering = request.childOrdering() != null ? request.childOrdering() : Ordering.FIXED;
		int repetitions = request.repetitions() != null ? request.repetitions() : 1;

		DesignNodeEntity saved = designNodeRepository.save(new DesignNodeEntity(
				designVersionId,
				request.parentId(),
				level.getId(),
				position,
				blankToNull(request.name()),
				control,
				ordering,
				repetitions
		));
		return designMapper.toNodeResponse(saved);
	}

	@Transactional
	public DesignNodeResponse updateNode(UUID designVersionId, UUID nodeId, UpdateDesignNodeRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignNodeEntity node = findNodeInDesign(designVersionId, nodeId);
		if (request.position() != null) {
			node.setPosition(request.position());
		}
		if (request.name() != null) {
			node.setName(blankToNull(request.name()));
		}
		if (request.control() != null) {
			node.setControl(request.control());
		}
		if (request.childOrdering() != null) {
			node.setChildOrdering(request.childOrdering());
		}
		if (request.repetitions() != null) {
			node.setRepetitions(request.repetitions());
		}
		return designMapper.toNodeResponse(designNodeRepository.save(node));
	}

	@Transactional
	public void deleteNode(UUID designVersionId, UUID nodeId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignNodeEntity node = findNodeInDesign(designVersionId, nodeId);
		designNodeRepository.delete(node);
	}

	@Transactional
	public DesignValueResponse upsertValue(
			UUID designVersionId, UUID nodeId, UpsertDesignValueRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignNodeEntity node = findNodeInDesign(designVersionId, nodeId);
		if (request.conditionId() != null) {
			findConditionInDesign(designVersionId, request.conditionId());
		}
		if (request.value() == null || request.value().isNull()) {
			throw new DesignValidationException("Design value cannot be null");
		}

		SchemaVersionResponse schema = schemaService.getById(version.getSchemaVersionId());
		validateServerControlledValue(schema, request.variableId(), request.value());

		DesignValueEntity entity = (request.conditionId() == null
				? designValueRepository.findByNodeIdAndConditionIdIsNullAndVariableId(node.getId(), request.variableId())
				: designValueRepository.findByNodeIdAndConditionIdAndVariableId(
						node.getId(), request.conditionId(), request.variableId()))
				.map(existing -> {
					existing.setValue(request.value());
					return existing;
				})
				.orElseGet(() -> new DesignValueEntity(
						node.getId(), request.conditionId(), request.variableId(), request.value()));

		return designMapper.toValueResponse(designValueRepository.save(entity));
	}

	@Transactional
	public void deleteValue(UUID designVersionId, UUID valueId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignValueEntity value = designValueRepository.findById(valueId)
				.orElseThrow(() -> new DesignResourceNotFoundException("Design value not found",
						"Design value with id '" + valueId + "' was not found"));
		findNodeInDesign(designVersionId, value.getNodeId());
		designValueRepository.delete(value);
	}

	@Transactional
	public DesignFactorResponse upsertFactor(
			UUID designVersionId, UUID nodeId, UpsertDesignFactorRequest request) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignNodeEntity node = findNodeInDesign(designVersionId, nodeId);
		SchemaVersionResponse schema = schemaService.getById(version.getSchemaVersionId());
		validateFactorLevels(schema, request.variableId(), request.levels());

		DesignFactorEntity entity = designFactorRepository.findByNodeIdAndVariableId(node.getId(), request.variableId())
				.map(existing -> {
					existing.setLevels(request.levels());
					return existing;
				})
				.orElseGet(() -> new DesignFactorEntity(node.getId(), request.variableId(), request.levels()));

		return designMapper.toFactorResponse(designFactorRepository.save(entity));
	}

	@Transactional
	public void deleteFactor(UUID designVersionId, UUID factorId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);
		DesignFactorEntity factor = designFactorRepository.findById(factorId)
				.orElseThrow(() -> new DesignResourceNotFoundException("Design factor not found",
						"Design factor with id '" + factorId + "' was not found"));
		findNodeInDesign(designVersionId, factor.getNodeId());
		designFactorRepository.delete(factor);
	}

	@Transactional
	public DesignVersionResponse lock(UUID designVersionId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		requireUnlocked(version);

		SchemaVersionResponse schema = schemaService.getById(version.getSchemaVersionId());
		List<DesignLevelEntity> levels = designLevelRepository.findByDesignVersionIdOrderByDepthAsc(designVersionId);
		if (levels.isEmpty()) {
			throw new DesignValidationException("Design version must define at least one level before locking");
		}
		for (int i = 0; i < levels.size(); i++) {
			if (levels.get(i).getDepth() != i) {
				throw new DesignValidationException("Design level depths must be contiguous starting at 0");
			}
		}
		if (schema.expectedLevels() != null) {
			List<String> actualNames = levels.stream().map(DesignLevelEntity::getName).toList();
			if (!schema.expectedLevels().equals(actualNames)) {
				throw new DesignValidationException("Design levels " + actualNames
						+ " do not match schema expectedLevels " + schema.expectedLevels());
			}
		}

		List<DesignNodeEntity> nodes = designNodeRepository.findByDesignVersionIdOrderByPositionAscIdAsc(designVersionId);
		long rootCount = nodes.stream().filter(n -> n.getParentId() == null).count();
		if (rootCount == 0) {
			throw new DesignValidationException("Design version must contain at least one root node before locking");
		}

		List<UUID> nodeIds = nodes.stream().map(DesignNodeEntity::getId).toList();
		for (DesignValueEntity val : designValueRepository.findByNodeIdIn(nodeIds)) {
			validateServerControlledValue(schema, val.getVariableId(), val.getValue());
		}
		for (DesignFactorEntity fac : designFactorRepository.findByNodeIdIn(nodeIds)) {
			validateFactorLevels(schema, fac.getVariableId(), fac.getLevels());
		}

		version.setLocked(true);
		DesignVersionEntity saved = designVersionRepository.save(version);
		return toFullResponse(saved);
	}

	@Transactional
	public ExperimentResponse activate(UUID designVersionId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		if (!version.isLocked()) {
			throw new DesignConflictException(
					"Design version is not locked",
					"Lock a design version before setting it as active on its experiment");
		}
		return experimentService.setActiveDesignVersion(version.getExperimentId(), version.getId());
	}

	@Transactional(readOnly = true)
	public List<EffectiveValueResponse> getEffectiveValues(
			UUID designVersionId, UUID nodeId, UUID conditionId) {
		DesignVersionEntity version = findVersionOrThrow(designVersionId);
		findNodeInDesign(designVersionId, nodeId);
		if (conditionId != null) {
			findConditionInDesign(designVersionId, conditionId);
		}

		Map<UUID, EffectiveValueResponse> resolved = new LinkedHashMap<>();
		for (DesignJdbcRepository.CascadedValueRow row : designJdbcRepository.findEffectiveDesignValues(nodeId, conditionId)) {
			resolved.put(row.variableId(), new EffectiveValueResponse(
					row.variableId(), row.key(), row.value(), "server"));
		}

		SchemaVersionResponse schema = schemaService.getById(version.getSchemaVersionId());
		for (SchemaVariableResponse variable : schema.variables()) {
			if (variable.kind() == VariableKind.PARAMETER
					&& variable.defaultValue() != null
					&& !variable.defaultValue().isNull()
					&& !resolved.containsKey(variable.variableId())) {
				resolved.put(variable.variableId(), new EffectiveValueResponse(
						variable.variableId(), variable.key(), variable.defaultValue(), "default"));
			}
		}

		return resolved.values().stream()
				.sorted(Comparator.comparing(EffectiveValueResponse::key))
				.toList();
	}

	private void cloneDesignContent(UUID sourceVersionId, UUID targetVersionId, SchemaVersionResponse targetSchema) {
		List<DesignLevelEntity> sourceLevels = designLevelRepository.findByDesignVersionIdOrderByDepthAsc(sourceVersionId);
		Map<UUID, UUID> levelIdMap = new HashMap<>();
		Map<UUID, Integer> sourceLevelDepth = new HashMap<>();
		for (DesignLevelEntity src : sourceLevels) {
			sourceLevelDepth.put(src.getId(), src.getDepth());
			DesignLevelEntity copy = designLevelRepository.save(
					new DesignLevelEntity(targetVersionId, src.getDepth(), src.getName()));
			levelIdMap.put(src.getId(), copy.getId());
		}

		List<ConditionEntity> sourceConditions = conditionRepository.findByDesignVersionIdOrderByKeyAsc(sourceVersionId);
		Map<UUID, UUID> conditionIdMap = new HashMap<>();
		for (ConditionEntity src : sourceConditions) {
			ConditionEntity copy = conditionRepository.save(
					new ConditionEntity(targetVersionId, src.getKey(), src.getTargetCount()));
			conditionIdMap.put(src.getId(), copy.getId());
		}

		List<DesignNodeEntity> sourceNodes = new ArrayList<>(
				designNodeRepository.findByDesignVersionIdOrderByPositionAscIdAsc(sourceVersionId));
		sourceNodes.sort(Comparator.comparingInt((DesignNodeEntity n) -> sourceLevelDepth.getOrDefault(n.getLevelId(), 0))
				.thenComparingInt(DesignNodeEntity::getPosition));

		Map<UUID, UUID> nodeIdMap = new HashMap<>();
		for (DesignNodeEntity src : sourceNodes) {
			UUID newParentId = src.getParentId() == null ? null : nodeIdMap.get(src.getParentId());
			DesignNodeEntity copy = designNodeRepository.save(new DesignNodeEntity(
					targetVersionId,
					newParentId,
					levelIdMap.get(src.getLevelId()),
					src.getPosition(),
					src.getName(),
					src.getControl(),
					src.getChildOrdering(),
					src.getRepetitions()
			));
			nodeIdMap.put(src.getId(), copy.getId());
		}

		if (!nodeIdMap.isEmpty()) {
			List<UUID> srcNodeIds = List.copyOf(nodeIdMap.keySet());
			for (DesignValueEntity srcVal : designValueRepository.findByNodeIdIn(srcNodeIds)) {
				validateServerControlledValue(targetSchema, srcVal.getVariableId(), srcVal.getValue());
				UUID newCondId = srcVal.getConditionId() == null ? null : conditionIdMap.get(srcVal.getConditionId());
				designValueRepository.save(new DesignValueEntity(
						nodeIdMap.get(srcVal.getNodeId()), newCondId, srcVal.getVariableId(), srcVal.getValue()));
			}
			for (DesignFactorEntity srcFac : designFactorRepository.findByNodeIdIn(srcNodeIds)) {
				validateFactorLevels(targetSchema, srcFac.getVariableId(), srcFac.getLevels());
				designFactorRepository.save(new DesignFactorEntity(
						nodeIdMap.get(srcFac.getNodeId()), srcFac.getVariableId(), srcFac.getLevels()));
			}
		}
	}

	private void validateServerControlledValue(SchemaVersionResponse schema, UUID variableId, JsonNode value) {
		SchemaVariableResponse variable = findSchemaVariable(schema, variableId);
		requireServerParameter(variable);
		schemaService.validateValue(variable.dataType(), value, variable.constraints());
	}

	private void validateFactorLevels(SchemaVersionResponse schema, UUID variableId, JsonNode levels) {
		SchemaVariableResponse variable = findSchemaVariable(schema, variableId);
		requireServerParameter(variable);
		if (levels == null || !levels.isArray() || levels.isEmpty()) {
			throw new DesignValidationException("Factor 'levels' must be a non-empty JSON array");
		}
		for (JsonNode item : levels) {
			if (item == null || item.isNull()) {
				throw new DesignValidationException("Factor 'levels' cannot contain null values");
			}
			schemaService.validateValue(variable.dataType(), item, variable.constraints());
		}
	}

	private static SchemaVariableResponse findSchemaVariable(SchemaVersionResponse schema, UUID variableId) {
		Map<UUID, SchemaVariableResponse> byId = schema.variables().stream()
				.collect(Collectors.toMap(SchemaVariableResponse::variableId, Function.identity()));
		SchemaVariableResponse variable = byId.get(variableId);
		if (variable == null) {
			throw new DesignValidationException("Variable '" + variableId + "' is not part of the target schema version");
		}
		return variable;
	}

	private static void requireServerParameter(SchemaVariableResponse variable) {
		if (variable.kind() != VariableKind.PARAMETER) {
			throw new DesignValidationException("Variable '" + variable.key() + "' is not a parameter variable");
		}
		if (variable.owner() != ValueOwner.SERVER) {
			throw new DesignValidationException("Variable '" + variable.key()
					+ "' is owned by '" + variable.owner().value() + "' and cannot be set by a design");
		}
	}

	private DesignVersionResponse toFullResponse(DesignVersionEntity entity) {
		UUID id = entity.getId();
		List<DesignLevelResponse> levels = designLevelRepository.findByDesignVersionIdOrderByDepthAsc(id).stream()
				.map(designMapper::toLevelResponse).toList();
		List<ConditionResponse> conditions = conditionRepository.findByDesignVersionIdOrderByKeyAsc(id).stream()
				.map(designMapper::toConditionResponse).toList();
		List<DesignNodeEntity> nodeEntities = designNodeRepository.findByDesignVersionIdOrderByPositionAscIdAsc(id);
		List<DesignNodeResponse> nodes = nodeEntities.stream().map(designMapper::toNodeResponse).toList();
		List<UUID> nodeIds = nodeEntities.stream().map(DesignNodeEntity::getId).toList();
		List<DesignValueResponse> values = nodeIds.isEmpty()
				? List.of()
				: designValueRepository.findByNodeIdIn(nodeIds).stream().map(designMapper::toValueResponse).toList();
		List<DesignFactorResponse> factors = nodeIds.isEmpty()
				? List.of()
				: designFactorRepository.findByNodeIdIn(nodeIds).stream().map(designMapper::toFactorResponse).toList();
		return designMapper.toResponse(entity, levels, conditions, nodes, values, factors);
	}

	private DesignVersionEntity findVersionOrThrow(UUID id) {
		return designVersionRepository.findById(id)
				.orElseThrow(() -> new DesignVersionNotFoundException(id));
	}

	private DesignLevelEntity findLevelInDesign(UUID designVersionId, UUID levelId) {
		DesignLevelEntity level = designLevelRepository.findById(levelId)
				.orElseThrow(() -> new DesignResourceNotFoundException("Design level not found",
						"Design level with id '" + levelId + "' was not found"));
		if (!level.getDesignVersionId().equals(designVersionId)) {
			throw new DesignValidationException("Design level does not belong to this design version");
		}
		return level;
	}

	private ConditionEntity findConditionInDesign(UUID designVersionId, UUID conditionId) {
		ConditionEntity condition = conditionRepository.findById(conditionId)
				.orElseThrow(() -> new DesignResourceNotFoundException("Condition not found",
						"Condition with id '" + conditionId + "' was not found"));
		if (!condition.getDesignVersionId().equals(designVersionId)) {
			throw new DesignValidationException("Condition does not belong to this design version");
		}
		return condition;
	}

	private DesignNodeEntity findNodeInDesign(UUID designVersionId, UUID nodeId) {
		DesignNodeEntity node = designNodeRepository.findById(nodeId)
				.orElseThrow(() -> new DesignResourceNotFoundException("Design node not found",
						"Design node with id '" + nodeId + "' was not found"));
		if (!node.getDesignVersionId().equals(designVersionId)) {
			throw new DesignValidationException("Design node does not belong to this design version");
		}
		return node;
	}

	private static void requireUnlocked(DesignVersionEntity entity) {
		if (entity.isLocked()) {
			throw new DesignVersionLockedException(entity.getId());
		}
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
