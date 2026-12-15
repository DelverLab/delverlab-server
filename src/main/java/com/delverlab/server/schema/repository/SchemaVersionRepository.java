package com.delverlab.server.schema.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.entity.SchemaVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SchemaVersionRepository extends JpaRepository<SchemaVersionEntity, UUID> {

	List<SchemaVersionEntity> findByTemplateIdOrderByVersionAsc(UUID templateId);

	@Query("select coalesce(max(s.version), 0) from SchemaVersionEntity s where s.templateId = :templateId")
	int findMaxVersionByTemplateId(@Param("templateId") UUID templateId);

}
