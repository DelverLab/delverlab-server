package com.delverlab.server.design.dto;

import java.util.UUID;

import com.delverlab.server.design.model.NodeControl;
import com.delverlab.server.design.model.Ordering;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDesignNodeRequest(
		UUID parentId,
		@NotNull
		UUID levelId,
		@Min(0)
		Integer position,
		@Size(max = 200)
		String name,
		NodeControl control,
		Ordering childOrdering,
		@Min(1)
		Integer repetitions
) {
}
