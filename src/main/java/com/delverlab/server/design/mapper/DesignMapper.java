package com.delverlab.server.design.mapper;

import java.util.List;

import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.DesignFactorResponse;
import com.delverlab.server.design.dto.DesignLevelResponse;
import com.delverlab.server.design.dto.DesignNodeResponse;
import com.delverlab.server.design.dto.DesignValueResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.dto.DesignVersionSummaryResponse;
import com.delverlab.server.design.entity.ConditionEntity;
import com.delverlab.server.design.entity.DesignFactorEntity;
import com.delverlab.server.design.entity.DesignLevelEntity;
import com.delverlab.server.design.entity.DesignNodeEntity;
import com.delverlab.server.design.entity.DesignValueEntity;
import com.delverlab.server.design.entity.DesignVersionEntity;
import org.springframework.stereotype.Component;

@Component
public class DesignMapper {

	public DesignVersionSummaryResponse toSummaryResponse(DesignVersionEntity entity) {
		return new DesignVersionSummaryResponse(
				entity.getId(),
				entity.getExperimentId(),
				entity.getVersion(),
				entity.getSchemaVersionId(),
				entity.getBasedOnId(),
				entity.isLocked(),
				entity.getCreatedAt()
		);
	}

	public DesignVersionResponse toResponse(
			DesignVersionEntity entity,
			List<DesignLevelResponse> levels,
			List<ConditionResponse> conditions,
			List<DesignNodeResponse> nodes,
			List<DesignValueResponse> values,
			List<DesignFactorResponse> factors
	) {
		return new DesignVersionResponse(
				entity.getId(),
				entity.getExperimentId(),
				entity.getVersion(),
				entity.getSchemaVersionId(),
				entity.getBasedOnId(),
				entity.isLocked(),
				entity.getCreatedAt(),
				levels,
				conditions,
				nodes,
				values,
				factors
		);
	}

	public DesignLevelResponse toLevelResponse(DesignLevelEntity entity) {
		return new DesignLevelResponse(
				entity.getId(),
				entity.getDesignVersionId(),
				entity.getDepth(),
				entity.getName()
		);
	}

	public ConditionResponse toConditionResponse(ConditionEntity entity) {
		return new ConditionResponse(
				entity.getId(),
				entity.getDesignVersionId(),
				entity.getKey(),
				entity.getTargetCount()
		);
	}

	public DesignNodeResponse toNodeResponse(DesignNodeEntity entity) {
		return new DesignNodeResponse(
				entity.getId(),
				entity.getDesignVersionId(),
				entity.getParentId(),
				entity.getLevelId(),
				entity.getPosition(),
				entity.getName(),
				entity.getControl(),
				entity.getChildOrdering(),
				entity.getRepetitions()
		);
	}

	public DesignValueResponse toValueResponse(DesignValueEntity entity) {
		return new DesignValueResponse(
				entity.getId(),
				entity.getNodeId(),
				entity.getConditionId(),
				entity.getVariableId(),
				entity.getValue()
		);
	}

	public DesignFactorResponse toFactorResponse(DesignFactorEntity entity) {
		return new DesignFactorResponse(
				entity.getId(),
				entity.getNodeId(),
				entity.getVariableId(),
				entity.getLevels()
		);
	}

}
