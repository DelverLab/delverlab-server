package com.delverlab.server.plan.model;

import java.util.UUID;

import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;

public record PlanInput(
		DesignVersionResponse design,
		SchemaVersionResponse schema,
		UUID conditionId,
		long seed,
		int participantIndex
) {
}
