package com.delverlab.server.plan.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.delverlab.server.design.model.NodeControl;

public record PlanNodeResponse(
		UUID designNodeId,
		String level,
		String name,
		int depth,
		int index,
		int count,
		boolean leaf,
		NodeControl control,
		Map<String, ResolvedPlanValue> params,
		List<PlanNodeResponse> children
) {
}
