package com.delverlab.server.variable.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.delverlab.server.template.service.TemplateService;
import com.delverlab.server.variable.dto.CreateVariableRequest;
import com.delverlab.server.variable.dto.UpdateVariableRequest;
import com.delverlab.server.variable.dto.VariableResponse;
import com.delverlab.server.variable.entity.VariableEntity;
import com.delverlab.server.variable.exception.VariableConflictException;
import com.delverlab.server.variable.exception.VariableNotFoundException;
import com.delverlab.server.variable.exception.VariableValidationException;
import com.delverlab.server.variable.mapper.VariableMapper;
import com.delverlab.server.variable.model.VariableKind;
import com.delverlab.server.variable.repository.VariableRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VariableService {

	private final VariableRepository variableRepository;
	private final VariableMapper variableMapper;
	private final TemplateService templateService;

	@Transactional
	public VariableResponse create(UUID templateId, CreateVariableRequest request) {
		templateService.requireExists(templateId);
		if (variableRepository.existsByTemplateIdAndKeyAndKind(templateId, request.key(), request.kind())) {
			throw new VariableConflictException(request.key(), request.kind());
		}
		if (request.replacesVariableId() != null) {
			VariableEntity replaced = variableRepository.findById(request.replacesVariableId())
					.orElseThrow(() -> new VariableNotFoundException(request.replacesVariableId()));
			if (!replaced.getTemplateId().equals(templateId)) {
				throw new VariableValidationException(
						"Replaced variable must belong to the same template");
			}
		}
		VariableEntity entity = new VariableEntity(
				templateId,
				request.key(),
				request.kind(),
				request.dataType(),
				blankToNull(request.unit()),
				blankToNull(request.label()),
				blankToNull(request.description()),
				request.replacesVariableId()
		);
		return variableMapper.toResponse(variableRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<VariableResponse> listByTemplate(UUID templateId, VariableKind kind) {
		templateService.requireExists(templateId);
		List<VariableEntity> entities = kind == null
				? variableRepository.findByTemplateIdOrderByKindAscKeyAsc(templateId)
				: variableRepository.findByTemplateIdAndKindOrderByKeyAsc(templateId, kind);
		return entities.stream().map(variableMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public VariableResponse getById(UUID id) {
		return variableMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional(readOnly = true)
	public Map<UUID, VariableResponse> getByIds(Collection<UUID> ids) {
		if (ids.isEmpty()) {
			return Map.of();
		}
		return variableRepository.findAllByIdIn(ids).stream()
				.map(variableMapper::toResponse)
				.collect(Collectors.toMap(VariableResponse::id, Function.identity()));
	}

	@Transactional
	public VariableResponse update(UUID id, UpdateVariableRequest request) {
		VariableEntity entity = findEntityOrThrow(id);
		if (request.label() != null) {
			entity.setLabel(blankToNull(request.label()));
		}
		if (request.description() != null) {
			entity.setDescription(blankToNull(request.description()));
		}
		return variableMapper.toResponse(variableRepository.save(entity));
	}

	private VariableEntity findEntityOrThrow(UUID id) {
		return variableRepository.findById(id)
				.orElseThrow(() -> new VariableNotFoundException(id));
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
