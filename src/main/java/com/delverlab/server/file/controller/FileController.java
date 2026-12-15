package com.delverlab.server.file.controller;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.file.dto.FileResponse;
import com.delverlab.server.file.dto.RegisterFileRequest;
import com.delverlab.server.file.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Files")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FileController {

	private final FileService fileService;

	@Operation(summary = "Register file metadata for a session (idempotent on device-generated id)")
	@PostMapping("/sessions/{sessionId}/files")
	public ResponseEntity<FileResponse> register(
			@PathVariable UUID sessionId,
			@Valid @RequestBody RegisterFileRequest request
	) {
		FileService.RegisterFileOutcome outcome = fileService.register(sessionId, request);
		if (!outcome.created()) {
			return ResponseEntity.ok(outcome.file());
		}
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
				.path("/api/v1/files/{id}")
				.buildAndExpand(outcome.file().id())
				.toUri();
		return ResponseEntity.created(location).body(outcome.file());
	}

	@Operation(summary = "List files belonging to a session")
	@GetMapping("/sessions/{sessionId}/files")
	public List<FileResponse> listBySession(@PathVariable UUID sessionId) {
		return fileService.listBySession(sessionId);
	}

	@Operation(summary = "Get file metadata by ID")
	@GetMapping("/files/{id}")
	public FileResponse getById(@PathVariable UUID id) {
		return fileService.getById(id);
	}

	@Operation(summary = "Upload raw file bytes and verify SHA-256 checksum")
	@PutMapping(value = "/files/{id}/content", consumes = MediaType.ALL_VALUE)
	public FileResponse uploadContent(
			@PathVariable UUID id,
			HttpServletRequest request
	) throws IOException {
		return fileService.uploadContent(id, request.getInputStream(), request.getContentType());
	}

	@Operation(summary = "Download completed file bytes")
	@GetMapping("/files/{id}/content")
	public ResponseEntity<InputStreamResource> downloadContent(@PathVariable UUID id) {
		FileService.FileDownload download = fileService.openContent(id);
		FileResponse meta = download.metadata();
		MediaType mediaType = meta.contentType() != null
				? MediaType.parseMediaType(meta.contentType())
				: MediaType.APPLICATION_OCTET_STREAM;
		ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
				.contentType(mediaType)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(meta.name()).build().toString());
		if (meta.sizeBytes() != null) {
			builder.contentLength(meta.sizeBytes());
		}
		return builder.body(new InputStreamResource(download.stream()));
	}

	@Operation(summary = "Delete file metadata and stored blob")
	@DeleteMapping("/files/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		fileService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
