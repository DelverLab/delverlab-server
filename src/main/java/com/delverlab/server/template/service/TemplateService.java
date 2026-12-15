package com.delverlab.server.template.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.template.dto.CreateTemplateRequest;
import com.delverlab.server.template.dto.TemplateResponse;
import com.delverlab.server.template.dto.UpdateTemplateRequest;
import com.delverlab.server.template.entity.TemplateEntity;
import com.delverlab.server.template.exception.TemplateKeyConflictException;
import com.delverlab.server.template.exception.TemplateNotFoundException;
import com.delverlab.server.template.mapper.TemplateMapper;
import com.delverlab.server.template.repository.TemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TemplateService {

	private final TemplateRepository templateRepository;
	private final TemplateMapper templateMapper;

	@Transactional
	public TemplateResponse create(CreateTemplateRequest request) {
		if (templateRepository.existsByKey(request.key())) {
			throw new TemplateKeyConflictException(request.key());
		}
		TemplateEntity entity = new TemplateEntity(request.key(), request.name().trim());
		return templateMapper.toResponse(templateRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<TemplateResponse> list() {
		return templateRepository.findAllByOrderByCreatedAtAsc().stream()
				.map(templateMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public TemplateResponse getById(UUID id) {
		return templateMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional
	public TemplateResponse update(UUID id, UpdateTemplateRequest request) {
		TemplateEntity entity = findEntityOrThrow(id);
		entity.setName(request.name().trim());
		return templateMapper.toResponse(templateRepository.save(entity));
	}

	@Transactional
	public void delete(UUID id) {
		TemplateEntity entity = findEntityOrThrow(id);
		templateRepository.delete(entity);
	}

	@Transactional(readOnly = true)
	public void requireExists(UUID id) {
		if (!templateRepository.existsById(id)) {
			throw new TemplateNotFoundException(id);
		}
	}

	private TemplateEntity findEntityOrThrow(UUID id) {
		return templateRepository.findById(id)
				.orElseThrow(() -> new TemplateNotFoundException(id));
	}

}
