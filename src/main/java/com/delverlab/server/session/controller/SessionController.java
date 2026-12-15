package com.delverlab.server.session.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.session.dto.CreateSessionRequest;
import com.delverlab.server.session.dto.IngestRecordedValueRequest;
import com.delverlab.server.session.dto.IngestResultResponse;
import com.delverlab.server.session.dto.IngestSessionBatchRequest;
import com.delverlab.server.session.dto.IngestSessionEventRequest;
import com.delverlab.server.session.dto.IngestSessionNodeRequest;
import com.delverlab.server.session.dto.RecordedValueResponse;
import com.delverlab.server.session.dto.SessionEventResponse;
import com.delverlab.server.session.dto.SessionNodeResponse;
import com.delverlab.server.session.dto.SessionResponse;
import com.delverlab.server.session.dto.UpdateSessionRequest;
import com.delverlab.server.session.service.SessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Sessions")
@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
public class SessionController {

	private final SessionService sessionService;

	@Operation(summary = "Create or idempotently upload a session (resolves condition and plan for live/ticket)")
	@PostMapping
	public ResponseEntity<SessionResponse> create(@Valid @RequestBody CreateSessionRequest request) {
		SessionService.CreateSessionOutcome outcome = sessionService.create(request);
		if (!outcome.created()) {
			return ResponseEntity.ok(outcome.session());
		}
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(outcome.session().id())
				.toUri();
		return ResponseEntity.created(location).body(outcome.session());
	}

	@Operation(summary = "List sessions with optional filters")
	@GetMapping
	public List<SessionResponse> list(
			@RequestParam(required = false) UUID designVersionId,
			@RequestParam(required = false) UUID buildId,
			@RequestParam(required = false) UUID participantId,
			@RequestParam(required = false) UUID deviceId
	) {
		return sessionService.list(designVersionId, buildId, participantId, deviceId);
	}

	@Operation(summary = "Subscribe to live session lifecycle updates (Server-Sent Events)")
	@GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter stream() {
		return sessionService.subscribeLiveStatus();
	}

	@Operation(summary = "Get a session by ID")
	@GetMapping("/{id}")
	public SessionResponse getById(@PathVariable UUID id) {
		return sessionService.getById(id);
	}

	@Operation(summary = "Update session timestamps (startedAt / endedAt)")
	@PatchMapping("/{id}")
	public SessionResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateSessionRequest request
	) {
		return sessionService.update(id, request);
	}

	@Operation(summary = "Idempotently ingest executed session nodes")
	@PostMapping("/{id}/nodes")
	public IngestResultResponse ingestNodes(
			@PathVariable UUID id,
			@RequestBody List<@Valid IngestSessionNodeRequest> nodes
	) {
		return sessionService.ingestNodes(id, nodes);
	}

	@Operation(summary = "List executed nodes for a session")
	@GetMapping("/{id}/nodes")
	public List<SessionNodeResponse> listNodes(@PathVariable UUID id) {
		return sessionService.listNodes(id);
	}

	@Operation(summary = "Idempotently ingest recorded values for session nodes")
	@PostMapping("/{id}/values")
	public IngestResultResponse ingestValues(
			@PathVariable UUID id,
			@RequestBody List<@Valid IngestRecordedValueRequest> values
	) {
		return sessionService.ingestValues(id, values);
	}

	@Operation(summary = "List recorded values for a session")
	@GetMapping("/{id}/values")
	public List<RecordedValueResponse> listValues(@PathVariable UUID id) {
		return sessionService.listValues(id);
	}

	@Operation(summary = "Idempotently ingest session events")
	@PostMapping("/{id}/events")
	public IngestResultResponse ingestEvents(
			@PathVariable UUID id,
			@RequestBody List<@Valid IngestSessionEventRequest> events
	) {
		return sessionService.ingestEvents(id, events);
	}

	@Operation(summary = "List events for a session")
	@GetMapping("/{id}/events")
	public List<SessionEventResponse> listEvents(@PathVariable UUID id) {
		return sessionService.listEvents(id);
	}

	@Operation(summary = "Idempotently ingest nodes, recorded values, and events in a single batch")
	@PostMapping("/{id}/ingest")
	public IngestResultResponse ingestBatch(
			@PathVariable UUID id,
			@Valid @RequestBody IngestSessionBatchRequest request
	) {
		return sessionService.ingestBatch(id, request);
	}

}
