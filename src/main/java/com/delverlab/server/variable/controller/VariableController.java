package com.delverlab.server.variable.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.variable.dto.CreateVariableRequest;
import com.delverlab.server.variable.dto.UpdateVariableRequest;
import com.delverlab.server.variable.dto.VariableResponse;
import com.delverlab.server.variable.model.VariableKind;
import com.delverlab.server.variable.service.VariableService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Variables", description = "Named parameters, results, and participant attributes with immutable identity")
public class VariableController {

	private final VariableService variableService;

	@PostMapping("/templates/{templateId}/variables")
	@Operation(summary = "Create a variable in a template")
	public ResponseEntity<VariableResponse> create(
			@PathVariable UUID templateId,
			@Valid @RequestBody CreateVariableRequest request
	) {
		VariableResponse created = variableService.create(templateId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/variables/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/templates/{templateId}/variables")
	@Operation(summary = "List variables of a template")
	public List<VariableResponse> listByTemplate(
			@PathVariable UUID templateId,
			@RequestParam(required = false) VariableKind kind
	) {
		return variableService.listByTemplate(templateId, kind);
	}

	@GetMapping("/variables/{id}")
	@Operation(summary = "Get a variable by ID")
	public VariableResponse getById(@PathVariable UUID id) {
		return variableService.getById(id);
	}

	@PatchMapping("/variables/{id}")
	@Operation(summary = "Update cosmetic fields (label and description) of a variable")
	public VariableResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateVariableRequest request
	) {
		return variableService.update(id, request);
	}

}
