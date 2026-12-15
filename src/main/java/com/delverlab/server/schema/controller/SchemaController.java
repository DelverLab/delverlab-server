package com.delverlab.server.schema.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.dto.CreateSchemaVersionRequest;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.dto.SchemaVersionSummaryResponse;
import com.delverlab.server.schema.dto.UpdateSchemaVersionRequest;
import com.delverlab.server.schema.dto.UpsertSchemaVariableRequest;
import com.delverlab.server.schema.service.SchemaService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Schemas", description = "Versioned variable contracts for templates")
public class SchemaController {

	private final SchemaService schemaService;

	@PostMapping("/templates/{templateId}/schemas")
	@Operation(summary = "Create a new draft schema version for a template")
	public ResponseEntity<SchemaVersionResponse> create(
			@PathVariable UUID templateId,
			@Valid @RequestBody(required = false) CreateSchemaVersionRequest request
	) {
		SchemaVersionResponse created = schemaService.create(templateId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/schemas/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/templates/{templateId}/schemas")
	@Operation(summary = "List schema versions of a template")
	public List<SchemaVersionSummaryResponse> listByTemplate(@PathVariable UUID templateId) {
		return schemaService.listByTemplate(templateId);
	}

	@GetMapping("/schemas/{id}")
	@Operation(summary = "Get a schema version with its declared variables")
	public SchemaVersionResponse getById(@PathVariable UUID id) {
		return schemaService.getById(id);
	}

	@PatchMapping("/schemas/{id}")
	@Operation(summary = "Update a draft schema version")
	public SchemaVersionResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateSchemaVersionRequest request
	) {
		return schemaService.update(id, request);
	}

	@PutMapping("/schemas/{id}/variables/{variableId}")
	@Operation(summary = "Declare or update a variable binding in a draft schema version")
	public SchemaVariableResponse upsertVariable(
			@PathVariable UUID id,
			@PathVariable UUID variableId,
			@Valid @RequestBody UpsertSchemaVariableRequest request
	) {
		return schemaService.upsertVariable(id, variableId, request);
	}

	@DeleteMapping("/schemas/{id}/variables/{variableId}")
	@Operation(summary = "Remove a variable binding from a draft schema version")
	public ResponseEntity<Void> removeVariable(
			@PathVariable UUID id,
			@PathVariable UUID variableId
	) {
		schemaService.removeVariable(id, variableId);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/schemas/{id}/publish")
	@Operation(summary = "Publish a draft schema version, computing its hash and locking it")
	public SchemaVersionResponse publish(@PathVariable UUID id) {
		return schemaService.publish(id);
	}

}
