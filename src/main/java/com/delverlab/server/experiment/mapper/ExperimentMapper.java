package com.delverlab.server.experiment.mapper;

import com.delverlab.server.experiment.dto.ExperimentResponse;
import com.delverlab.server.experiment.entity.ExperimentEntity;
import org.springframework.stereotype.Component;

@Component
public class ExperimentMapper {

	public ExperimentResponse toResponse(ExperimentEntity entity) {
		return new ExperimentResponse(
				entity.getId(),
				entity.getTemplateId(),
				entity.getName(),
				entity.getActiveDesignVersionId(),
				entity.getCreatedAt()
		);
	}

}
