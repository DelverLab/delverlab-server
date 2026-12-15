package com.delverlab.server.schema.mapper;

import java.util.List;

import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.dto.SchemaVersionSummaryResponse;
import com.delverlab.server.schema.entity.SchemaVariableEntity;
import com.delverlab.server.schema.entity.SchemaVersionEntity;
import com.delverlab.server.variable.dto.VariableResponse;
import org.springframework.stereotype.Component;

@Component
public class SchemaMapper {

	public SchemaVersionSummaryResponse toSummaryResponse(SchemaVersionEntity entity) {
		return new SchemaVersionSummaryResponse(
				entity.getId(),
				entity.getTemplateId(),
				entity.getVersion(),
				entity.getStatus(),
				entity.getHash(),
				entity.getExpectedLevels(),
				entity.getCreatedAt(),
				entity.getPublishedAt()
		);
	}

	public SchemaVersionResponse toResponse(
			SchemaVersionEntity entity,
			List<SchemaVariableResponse> variables
	) {
		return new SchemaVersionResponse(
				entity.getId(),
				entity.getTemplateId(),
				entity.getVersion(),
				entity.getStatus(),
				entity.getHash(),
				entity.getExpectedLevels(),
				entity.getCreatedAt(),
				entity.getPublishedAt(),
				variables
		);
	}

	public SchemaVariableResponse toVariableResponse(
			SchemaVariableEntity binding,
			VariableResponse variable
	) {
		return new SchemaVariableResponse(
				variable.id(),
				variable.key(),
				variable.kind(),
				variable.dataType(),
				variable.unit(),
				variable.label(),
				binding.getOwner(),
				binding.isRequired(),
				binding.getDefaultValue(),
				binding.getConstraints()
		);
	}

}
