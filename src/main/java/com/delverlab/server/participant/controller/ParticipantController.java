package com.delverlab.server.participant.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.participant.dto.CreateParticipantRequest;
import com.delverlab.server.participant.dto.ParticipantResponse;
import com.delverlab.server.participant.service.ParticipantService;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Participants")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ParticipantController {

	private final ParticipantService participantService;

	@Operation(summary = "Enrol a participant in an experiment")
	@PostMapping("/experiments/{experimentId}/participants")
	public ResponseEntity<ParticipantResponse> create(
			@PathVariable UUID experimentId,
			@Valid @RequestBody CreateParticipantRequest request
	) {
		ParticipantResponse created = participantService.create(experimentId, request);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/participants/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Operation(summary = "List participants enrolled in an experiment")
	@GetMapping("/experiments/{experimentId}/participants")
	public List<ParticipantResponse> listByExperiment(@PathVariable UUID experimentId) {
		return participantService.listByExperiment(experimentId);
	}

	@Operation(summary = "Get a participant by ID")
	@GetMapping("/participants/{id}")
	public ParticipantResponse getById(@PathVariable UUID id) {
		return participantService.getById(id);
	}

	@Operation(summary = "Remove a participant")
	@DeleteMapping("/participants/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		participantService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
