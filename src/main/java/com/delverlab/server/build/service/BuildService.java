package com.delverlab.server.build.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.build.dto.BuildResponse;
import com.delverlab.server.build.dto.CreateBuildRequest;
import com.delverlab.server.build.entity.BuildEntity;
import com.delverlab.server.build.exception.BuildConflictException;
import com.delverlab.server.build.exception.BuildNotFoundException;
import com.delverlab.server.build.exception.BuildValidationException;
import com.delverlab.server.build.mapper.BuildMapper;
import com.delverlab.server.build.repository.BuildRepository;
import com.delverlab.server.schema.dto.SchemaVersionSummaryResponse;
import com.delverlab.server.schema.model.SchemaStatus;
import com.delverlab.server.schema.service.SchemaService;
import com.delverlab.server.template.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuildService {

	private final BuildRepository buildRepository;
	private final BuildMapper buildMapper;
	private final TemplateService templateService;
	private final SchemaService schemaService;

	@Transactional
	public BuildResponse create(UUID templateId, CreateBuildRequest request) {
		templateService.requireExists(templateId);
		SchemaVersionSummaryResponse schema = schemaService.getSummaryById(request.schemaVersionId());
		if (!schema.templateId().equals(templateId)) {
			throw new BuildValidationException(
					"Schema version does not belong to this template");
		}
		if (schema.status() != SchemaStatus.PUBLISHED) {
			throw new BuildConflictException(
					"Schema version is not published",
					"Builds can only target a published schema version");
		}
		String expectedHash = blankToNull(request.schemaHash());
		if (expectedHash != null && !expectedHash.equals(schema.hash())) {
			throw new BuildConflictException(
					"Schema hash mismatch",
					"Provided schemaHash does not match the published schema version hash");
		}

		String version = request.version().trim();
		String platform = blankToNull(request.platform());
		boolean duplicate = platform == null
				? buildRepository.existsByTemplateIdAndVersionAndPlatformIsNull(templateId, version)
				: buildRepository.existsByTemplateIdAndVersionAndPlatform(templateId, version, platform);
		if (duplicate) {
			throw new BuildConflictException(
					"Build already exists",
					"Build version '" + version + "'"
							+ (platform == null ? "" : " for platform '" + platform + "'")
							+ " is already registered for this template");
		}

		BuildEntity entity = new BuildEntity(templateId, schema.id(), version, platform);
		return buildMapper.toResponse(buildRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<BuildResponse> listByTemplate(UUID templateId, UUID schemaVersionId) {
		templateService.requireExists(templateId);
		List<BuildEntity> entities = schemaVersionId == null
				? buildRepository.findByTemplateIdOrderByUploadedAtDesc(templateId)
				: buildRepository.findByTemplateIdAndSchemaVersionIdOrderByUploadedAtDesc(templateId, schemaVersionId);
		return entities.stream().map(buildMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public BuildResponse getById(UUID id) {
		return buildMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional
	public void delete(UUID id) {
		BuildEntity entity = findEntityOrThrow(id);
		buildRepository.delete(entity);
	}

	private BuildEntity findEntityOrThrow(UUID id) {
		return buildRepository.findById(id)
				.orElseThrow(() -> new BuildNotFoundException(id));
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
