package com.delverlab.server.template.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.template.dto.CreateTemplateRequest;
import com.delverlab.server.template.dto.TemplateResponse;
import com.delverlab.server.template.dto.UpdateTemplateRequest;
import com.delverlab.server.template.service.TemplateService;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/templates")
@RequiredArgsConstructor
@Tag(name = "Templates", description = "Task kinds that group variables, schema versions, and builds")
public class TemplateController {

	private final TemplateService templateService;

	@PostMapping
	@Operation(summary = "Create a template")
	public ResponseEntity<TemplateResponse> create(@Valid @RequestBody CreateTemplateRequest request) {
		TemplateResponse created = templateService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping
	@Operation(summary = "List templates")
	public List<TemplateResponse> list() {
		return templateService.list();
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a template by ID")
	public TemplateResponse getById(@PathVariable UUID id) {
		return templateService.getById(id);
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Rename a template")
	public TemplateResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateTemplateRequest request) {
		return templateService.update(id, request);
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Delete a template")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		templateService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
