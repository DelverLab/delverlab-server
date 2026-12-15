package com.delverlab.server.plan.service;

import java.util.UUID;

import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.service.DesignService;
import com.delverlab.server.plan.dto.PreviewPlanRequest;
import com.delverlab.server.plan.dto.SessionPlanResponse;
import com.delverlab.server.plan.model.PlanInput;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.service.SchemaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanService {

	private final PlanEngine planEngine;
	private final DesignService designService;
	private final SchemaService schemaService;

	@Transactional(readOnly = true)
	public SessionPlanResponse preview(PreviewPlanRequest request) {
		int participantIndex = request.participantIndex() != null ? request.participantIndex() : 0;
		return generate(request.designVersionId(), request.conditionId(), request.seed(), participantIndex);
	}

	@Transactional(readOnly = true)
	public SessionPlanResponse generate(
			UUID designVersionId,
			UUID conditionId,
			long seed,
			int participantIndex
	) {
		DesignVersionResponse design = designService.getById(designVersionId);
		SchemaVersionResponse schema = schemaService.getById(design.schemaVersionId());
		return planEngine.generate(new PlanInput(design, schema, conditionId, seed, participantIndex));
	}

}
