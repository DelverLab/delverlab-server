package com.delverlab.server.build.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.build.dto.BuildResponse;
import com.delverlab.server.build.dto.CreateBuildRequest;
import com.delverlab.server.build.service.BuildService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@Tag(name = "Builds", description = "Executable builds registered against a published schema version")
public class BuildController {

	private final BuildService buildService;

	@PostMapping("/templates/{templateId}/builds")
	@Operation(summary = "Register a build for a template")
	public ResponseEntity<BuildResponse> create(
			@PathVariable UUID templateId,
			@Valid @RequestBody CreateBuildRequest request
	) {
		BuildResponse created = buildService.create(templateId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/builds/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/templates/{templateId}/builds")
	@Operation(summary = "List builds registered for a template")
	public List<BuildResponse> listByTemplate(
			@PathVariable UUID templateId,
			@RequestParam(required = false) UUID schemaVersionId
	) {
		return buildService.listByTemplate(templateId, schemaVersionId);
	}

	@GetMapping("/builds/{id}")
	@Operation(summary = "Get a build by ID")
	public BuildResponse getById(@PathVariable UUID id) {
		return buildService.getById(id);
	}

	@DeleteMapping("/builds/{id}")
	@Operation(summary = "Delete a build")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		buildService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
