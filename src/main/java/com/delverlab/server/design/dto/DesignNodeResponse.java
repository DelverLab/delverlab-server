package com.delverlab.server.design.dto;

import java.util.UUID;

import com.delverlab.server.design.model.NodeControl;
import com.delverlab.server.design.model.Ordering;

public record DesignNodeResponse(
		UUID id,
		UUID designVersionId,
		UUID parentId,
		UUID levelId,
		int position,
		String name,
		NodeControl control,
		Ordering childOrdering,
		int repetitions
) {
}
