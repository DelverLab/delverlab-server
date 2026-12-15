package com.delverlab.server.experiment.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.experiment.dto.CreateExperimentRequest;
import com.delverlab.server.experiment.dto.ExperimentResponse;
import com.delverlab.server.experiment.dto.UpdateExperimentRequest;
import com.delverlab.server.experiment.service.ExperimentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Experiments")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ExperimentController {

	private final ExperimentService experimentService;

	@Operation(summary = "Create an experiment for a template")
	@PostMapping("/templates/{templateId}/experiments")
	public ResponseEntity<ExperimentResponse> create(
			@PathVariable UUID templateId,
			@Valid @RequestBody CreateExperimentRequest request
	) {
		ExperimentResponse created = experimentService.create(templateId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/experiments/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Operation(summary = "List experiments")
	@GetMapping("/experiments")
	public List<ExperimentResponse> list(@RequestParam(required = false) UUID templateId) {
		return experimentService.list(templateId);
	}

	@Operation(summary = "List experiments for a template")
	@GetMapping("/templates/{templateId}/experiments")
	public List<ExperimentResponse> listByTemplate(@PathVariable UUID templateId) {
		return experimentService.list(templateId);
	}

	@Operation(summary = "Get an experiment by ID")
	@GetMapping("/experiments/{id}")
	public ExperimentResponse getById(@PathVariable UUID id) {
		return experimentService.getById(id);
	}

	@Operation(summary = "Rename an experiment")
	@PatchMapping("/experiments/{id}")
	public ExperimentResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateExperimentRequest request
	) {
		return experimentService.update(id, request);
	}

	@Operation(summary = "Clear the active design version of an experiment")
	@DeleteMapping("/experiments/{id}/active-design")
	public ExperimentResponse clearActiveDesign(@PathVariable UUID id) {
		return experimentService.clearActiveDesignVersion(id);
	}

	@Operation(summary = "Delete an experiment")
	@DeleteMapping("/experiments/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		experimentService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
