package com.delverlab.server.schema.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.entity.SchemaVariableEntity;
import com.delverlab.server.schema.entity.SchemaVariableId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchemaVariableRepository extends JpaRepository<SchemaVariableEntity, SchemaVariableId> {

	List<SchemaVariableEntity> findByIdSchemaVersionId(UUID schemaVersionId);

}
