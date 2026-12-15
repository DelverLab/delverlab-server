package com.delverlab.server.build.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.build.entity.BuildEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuildRepository extends JpaRepository<BuildEntity, UUID> {

	boolean existsByTemplateIdAndVersionAndPlatform(UUID templateId, String version, String platform);

	boolean existsByTemplateIdAndVersionAndPlatformIsNull(UUID templateId, String version);

	List<BuildEntity> findByTemplateIdOrderByUploadedAtDesc(UUID templateId);

	List<BuildEntity> findByTemplateIdAndSchemaVersionIdOrderByUploadedAtDesc(UUID templateId, UUID schemaVersionId);

}
