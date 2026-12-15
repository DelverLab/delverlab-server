package com.delverlab.server.experiment.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.experiment.dto.CreateExperimentRequest;
import com.delverlab.server.experiment.dto.ExperimentResponse;
import com.delverlab.server.experiment.dto.UpdateExperimentRequest;
import com.delverlab.server.experiment.entity.ExperimentEntity;
import com.delverlab.server.experiment.exception.ExperimentNotFoundException;
import com.delverlab.server.experiment.mapper.ExperimentMapper;
import com.delverlab.server.experiment.repository.ExperimentRepository;
import com.delverlab.server.template.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExperimentService {

	private final ExperimentRepository experimentRepository;
	private final ExperimentMapper experimentMapper;
	private final TemplateService templateService;

	@Transactional
	public ExperimentResponse create(UUID templateId, CreateExperimentRequest request) {
		templateService.requireExists(templateId);
		ExperimentEntity entity = new ExperimentEntity(templateId, request.name().trim());
		return experimentMapper.toResponse(experimentRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<ExperimentResponse> list(UUID templateId) {
		List<ExperimentEntity> entities;
		if (templateId != null) {
			templateService.requireExists(templateId);
			entities = experimentRepository.findByTemplateIdOrderByCreatedAtDesc(templateId);
		} else {
			entities = experimentRepository.findAllByOrderByCreatedAtDesc();
		}
		return entities.stream().map(experimentMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public ExperimentResponse getById(UUID id) {
		return experimentMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional(readOnly = true)
	public void requireExists(UUID id) {
		if (!experimentRepository.existsById(id)) {
			throw new ExperimentNotFoundException(id);
		}
	}

	@Transactional
	public ExperimentResponse update(UUID id, UpdateExperimentRequest request) {
		ExperimentEntity entity = findEntityOrThrow(id);
		entity.setName(request.name().trim());
		return experimentMapper.toResponse(experimentRepository.save(entity));
	}

	@Transactional
	public ExperimentResponse setActiveDesignVersion(UUID experimentId, UUID designVersionId) {
		ExperimentEntity entity = findEntityOrThrow(experimentId);
		entity.setActiveDesignVersionId(designVersionId);
		return experimentMapper.toResponse(experimentRepository.save(entity));
	}

	@Transactional
	public ExperimentResponse clearActiveDesignVersion(UUID experimentId) {
		return setActiveDesignVersion(experimentId, null);
	}

	@Transactional
	public void delete(UUID id) {
		ExperimentEntity entity = findEntityOrThrow(id);
		if (entity.getActiveDesignVersionId() != null) {
			entity.setActiveDesignVersionId(null);
			experimentRepository.saveAndFlush(entity);
		}
		experimentRepository.delete(entity);
	}

	private ExperimentEntity findEntityOrThrow(UUID id) {
		return experimentRepository.findById(id)
				.orElseThrow(() -> new ExperimentNotFoundException(id));
	}

}
