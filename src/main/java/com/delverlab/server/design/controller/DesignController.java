package com.delverlab.server.design.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.CreateConditionRequest;
import com.delverlab.server.design.dto.CreateDesignLevelRequest;
import com.delverlab.server.design.dto.CreateDesignNodeRequest;
import com.delverlab.server.design.dto.CreateDesignVersionRequest;
import com.delverlab.server.design.dto.DesignFactorResponse;
import com.delverlab.server.design.dto.DesignLevelResponse;
import com.delverlab.server.design.dto.DesignNodeResponse;
import com.delverlab.server.design.dto.DesignValueResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.dto.DesignVersionSummaryResponse;
import com.delverlab.server.design.dto.EffectiveValueResponse;
import com.delverlab.server.design.dto.UpdateConditionRequest;
import com.delverlab.server.design.dto.UpdateDesignNodeRequest;
import com.delverlab.server.design.dto.UpsertDesignFactorRequest;
import com.delverlab.server.design.dto.UpsertDesignValueRequest;
import com.delverlab.server.design.service.DesignService;
import com.delverlab.server.experiment.dto.ExperimentResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Designs")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class DesignController {

	private final DesignService designService;

	@Operation(summary = "Create a new design version for an experiment")
	@PostMapping("/experiments/{experimentId}/designs")
	public ResponseEntity<DesignVersionResponse> create(
			@PathVariable UUID experimentId,
			@RequestBody(required = false) CreateDesignVersionRequest request
	) {
		DesignVersionResponse created = designService.create(experimentId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/designs/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Operation(summary = "List design versions for an experiment")
	@GetMapping("/experiments/{experimentId}/designs")
	public List<DesignVersionSummaryResponse> listByExperiment(@PathVariable UUID experimentId) {
		return designService.listByExperiment(experimentId);
	}

	@Operation(summary = "Get a design version with levels, conditions, nodes, values and factors")
	@GetMapping("/designs/{id}")
	public DesignVersionResponse getById(@PathVariable UUID id) {
		return designService.getById(id);
	}

	@Operation(summary = "Add a hierarchy level to a draft design version")
	@PostMapping("/designs/{id}/levels")
	public ResponseEntity<DesignLevelResponse> addLevel(
			@PathVariable UUID id,
			@Valid @RequestBody CreateDesignLevelRequest request
	) {
		DesignLevelResponse created = designService.addLevel(id, request);
		return ResponseEntity.status(201).body(created);
	}

	@Operation(summary = "Delete a hierarchy level from a draft design version")
	@DeleteMapping("/designs/{id}/levels/{levelId}")
	public ResponseEntity<Void> deleteLevel(@PathVariable UUID id, @PathVariable UUID levelId) {
		designService.deleteLevel(id, levelId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Add a between-subject condition to a draft design version")
	@PostMapping("/designs/{id}/conditions")
	public ResponseEntity<ConditionResponse> addCondition(
			@PathVariable UUID id,
			@Valid @RequestBody CreateConditionRequest request
	) {
		ConditionResponse created = designService.addCondition(id, request);
		return ResponseEntity.status(201).body(created);
	}

	@Operation(summary = "Update a condition targetCount in a draft design version")
	@PatchMapping("/designs/{id}/conditions/{conditionId}")
	public ConditionResponse updateCondition(
			@PathVariable UUID id,
			@PathVariable UUID conditionId,
			@Valid @RequestBody UpdateConditionRequest request
	) {
		return designService.updateCondition(id, conditionId, request);
	}

	@Operation(summary = "Delete a condition from a draft design version")
	@DeleteMapping("/designs/{id}/conditions/{conditionId}")
	public ResponseEntity<Void> deleteCondition(@PathVariable UUID id, @PathVariable UUID conditionId) {
		designService.deleteCondition(id, conditionId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Add a node to a draft design version")
	@PostMapping("/designs/{id}/nodes")
	public ResponseEntity<DesignNodeResponse> addNode(
			@PathVariable UUID id,
			@Valid @RequestBody CreateDesignNodeRequest request
	) {
		DesignNodeResponse created = designService.addNode(id, request);
		return ResponseEntity.status(201).body(created);
	}

	@Operation(summary = "Update a node in a draft design version")
	@PatchMapping("/designs/{id}/nodes/{nodeId}")
	public DesignNodeResponse updateNode(
			@PathVariable UUID id,
			@PathVariable UUID nodeId,
			@Valid @RequestBody UpdateDesignNodeRequest request
	) {
		return designService.updateNode(id, nodeId, request);
	}

	@Operation(summary = "Delete a node from a draft design version")
	@DeleteMapping("/designs/{id}/nodes/{nodeId}")
	public ResponseEntity<Void> deleteNode(@PathVariable UUID id, @PathVariable UUID nodeId) {
		designService.deleteNode(id, nodeId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Set or update a cascading variable value on a design node")
	@PutMapping("/designs/{id}/nodes/{nodeId}/values")
	public DesignValueResponse upsertValue(
			@PathVariable UUID id,
			@PathVariable UUID nodeId,
			@Valid @RequestBody UpsertDesignValueRequest request
	) {
		return designService.upsertValue(id, nodeId, request);
	}

	@Operation(summary = "Delete a design value")
	@DeleteMapping("/designs/{id}/values/{valueId}")
	public ResponseEntity<Void> deleteValue(@PathVariable UUID id, @PathVariable UUID valueId) {
		designService.deleteValue(id, valueId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Set or update a factorial factor on a design node")
	@PutMapping("/designs/{id}/nodes/{nodeId}/factors")
	public DesignFactorResponse upsertFactor(
			@PathVariable UUID id,
			@PathVariable UUID nodeId,
			@Valid @RequestBody UpsertDesignFactorRequest request
	) {
		return designService.upsertFactor(id, nodeId, request);
	}

	@Operation(summary = "Delete a design factor")
	@DeleteMapping("/designs/{id}/factors/{factorId}")
	public ResponseEntity<Void> deleteFactor(@PathVariable UUID id, @PathVariable UUID factorId) {
		designService.deleteFactor(id, factorId);
		return ResponseEntity.noContent().build();
	}

	@Operation(summary = "Compute effective cascaded values at a design node")
	@GetMapping("/designs/{id}/nodes/{nodeId}/effective-values")
	public List<EffectiveValueResponse> getEffectiveValues(
			@PathVariable UUID id,
			@PathVariable UUID nodeId,
			@RequestParam(required = false) UUID conditionId
	) {
		return designService.getEffectiveValues(id, nodeId, conditionId);
	}

	@Operation(summary = "Lock a design version (making it immutable)")
	@PostMapping("/designs/{id}/lock")
	public DesignVersionResponse lock(@PathVariable UUID id) {
		return designService.lock(id);
	}

	@Operation(summary = "Set a locked design version as the active design for its experiment")
	@PostMapping("/designs/{id}/activate")
	public ExperimentResponse activate(@PathVariable UUID id) {
		return designService.activate(id);
	}

}
