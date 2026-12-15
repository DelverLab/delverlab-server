package com.delverlab.server.variable.mapper;

import com.delverlab.server.variable.dto.VariableResponse;
import com.delverlab.server.variable.entity.VariableEntity;
import org.springframework.stereotype.Component;

@Component
public class VariableMapper {

	public VariableResponse toResponse(VariableEntity entity) {
		return new VariableResponse(
				entity.getId(),
				entity.getTemplateId(),
				entity.getKey(),
				entity.getKind(),
				entity.getDataType(),
				entity.getUnit(),
				entity.getLabel(),
				entity.getDescription(),
				entity.getReplacesVariableId()
		);
	}

}
