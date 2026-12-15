package com.delverlab.server.plan.controller;

import com.delverlab.server.plan.dto.PreviewPlanRequest;
import com.delverlab.server.plan.dto.SessionPlanResponse;
import com.delverlab.server.plan.service.PlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Plans")
@RestController
@RequestMapping("/api/v1/plans")
@RequiredArgsConstructor
public class PlanController {

	private final PlanService planService;

	@Operation(summary = "Preview a deterministic session plan without persisting a session")
	@PostMapping("/preview")
	public SessionPlanResponse preview(@Valid @RequestBody PreviewPlanRequest request) {
		return planService.preview(request);
	}

}
