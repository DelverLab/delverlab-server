package com.delverlab.server.export.controller;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.export.service.ExportService;
import com.delverlab.server.session.dto.LeafRowResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@Tag(name = "Exports")
@RestController
@RequestMapping("/api/v1/exports")
@RequiredArgsConstructor
public class ExportController {

	private static final MediaType TEXT_CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");
	private static final MediaType APPLICATION_ZIP = MediaType.parseMediaType("application/zip");

	private final ExportService exportService;

	@Operation(summary = "Export tidy leaf rows as JSON")
	@GetMapping("/leaves.json")
	public List<LeafRowResponse> exportLeavesJson(
			@RequestParam(required = false) UUID experimentId,
			@RequestParam(required = false) UUID designVersionId,
			@RequestParam(required = false) UUID sessionId
	) {
		return exportService.getLeafRows(experimentId, designVersionId, sessionId);
	}

	@Operation(summary = "Export tidy leaf rows as wide CSV")
	@GetMapping(value = "/leaves.csv", produces = "text/csv")
	public ResponseEntity<String> exportLeavesCsv(
			@RequestParam(required = false) UUID experimentId,
			@RequestParam(required = false) UUID designVersionId,
			@RequestParam(required = false) UUID sessionId
	) {
		String csv = exportService.exportLeavesCsv(experimentId, designVersionId, sessionId);
		return ResponseEntity.ok()
				.contentType(TEXT_CSV)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename("leaves.csv").build().toString())
				.body(csv);
	}

	@Operation(summary = "Export a complete session package (metadata, leaves CSV, events, blobs) as ZIP")
	@GetMapping(value = "/sessions/{sessionId}.zip", produces = "application/zip")
	public ResponseEntity<StreamingResponseBody> exportSessionZip(@PathVariable UUID sessionId) {
		// Validate session exists before starting the streaming response
		exportService.getLeafRows(null, null, sessionId);
		StreamingResponseBody body = outputStream -> exportService.writeSessionZip(sessionId, outputStream);
		return ResponseEntity.ok()
				.contentType(APPLICATION_ZIP)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename("session-" + sessionId + ".zip").build().toString())
				.body(body);
	}

}
