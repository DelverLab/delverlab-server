package com.delverlab.server.file.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import com.delverlab.server.file.dto.FileResponse;
import com.delverlab.server.file.dto.RegisterFileRequest;
import com.delverlab.server.file.entity.FileEntity;
import com.delverlab.server.file.exception.FileConflictException;
import com.delverlab.server.file.exception.FileNotFoundException;
import com.delverlab.server.file.exception.FileValidationException;
import com.delverlab.server.file.mapper.FileMapper;
import com.delverlab.server.file.model.FileStatus;
import com.delverlab.server.file.repository.BlobStorage;
import com.delverlab.server.file.repository.FileRepository;
import com.delverlab.server.session.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileService {

	private final FileRepository fileRepository;
	private final BlobStorage blobStorage;
	private final FileMapper fileMapper;
	private final SessionService sessionService;

	@Transactional
	public RegisterFileOutcome register(UUID sessionId, RegisterFileRequest request) {
		if (request.id() != null) {
			Optional<FileEntity> existing = fileRepository.findById(request.id());
			if (existing.isPresent()) {
				return new RegisterFileOutcome(fileMapper.toResponse(existing.get()), false);
			}
		}

		if (request.sessionNodeId() != null) {
			sessionService.requireNodeBelongsToSession(sessionId, request.sessionNodeId());
		} else {
			sessionService.requireExists(sessionId);
		}

		String kind = request.kind().trim().toLowerCase(Locale.ROOT);
		String name = sanitizeFileName(request.name());
		String storageKey = buildStorageKey(sessionId, request.sessionNodeId(), kind, name);
		if (fileRepository.existsByStorageKey(storageKey)) {
			throw new FileConflictException(
					"File already exists",
					"A file with storage key '" + storageKey + "' is already registered");
		}

		UUID fileId = request.id() != null ? request.id() : UUID.randomUUID();
		FileEntity entity = new FileEntity(
				fileId,
				sessionId,
				request.sessionNodeId(),
				kind,
				name,
				storageKey,
				blankToNull(request.contentType()),
				request.sizeBytes(),
				request.sha256().toLowerCase(Locale.ROOT)
		);
		return new RegisterFileOutcome(fileMapper.toResponse(fileRepository.save(entity)), true);
	}

	@Transactional
	public FileResponse uploadContent(UUID fileId, InputStream body, String contentTypeHeader) {
		FileEntity entity = findEntityOrThrow(fileId);
		BlobStorage.StoredBlob stored;
		try {
			stored = blobStorage.store(entity.getStorageKey(), body);
		} catch (IOException ex) {
			throw new UncheckedIOException("Failed to store blob", ex);
		}

		if (!stored.sha256().equalsIgnoreCase(entity.getSha256())) {
			deleteQuietly(entity.getStorageKey());
			throw new FileValidationException("Uploaded file SHA-256 digest does not match registered sha256");
		}
		if (entity.getSizeBytes() != null && entity.getSizeBytes() != stored.sizeBytes()) {
			deleteQuietly(entity.getStorageKey());
			throw new FileValidationException("Uploaded file size (" + stored.sizeBytes()
					+ ") does not match registered sizeBytes (" + entity.getSizeBytes() + ")");
		}

		entity.setSizeBytes(stored.sizeBytes());
		if (entity.getContentType() == null && contentTypeHeader != null && !contentTypeHeader.isBlank()) {
			entity.setContentType(contentTypeHeader);
		}
		entity.setStatus(FileStatus.COMPLETE);
		return fileMapper.toResponse(fileRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<FileResponse> listBySession(UUID sessionId) {
		sessionService.requireExists(sessionId);
		return fileRepository.findBySessionIdOrderByCreatedAtAsc(sessionId).stream()
				.map(fileMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public FileResponse getById(UUID id) {
		return fileMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional(readOnly = true)
	public FileDownload openContent(UUID id) {
		FileEntity entity = findEntityOrThrow(id);
		if (entity.getStatus() != FileStatus.COMPLETE || !blobStorage.exists(entity.getStorageKey())) {
			throw new FileConflictException(
					"File content not available",
					"File '" + id + "' has not completed upload yet");
		}
		try {
			return new FileDownload(fileMapper.toResponse(entity), blobStorage.open(entity.getStorageKey()));
		} catch (IOException ex) {
			throw new UncheckedIOException("Failed to read blob", ex);
		}
	}

	@Transactional
	public void delete(UUID id) {
		FileEntity entity = findEntityOrThrow(id);
		String storageKey = entity.getStorageKey();
		fileRepository.delete(entity);
		deleteQuietly(storageKey);
	}

	private FileEntity findEntityOrThrow(UUID id) {
		return fileRepository.findById(id)
				.orElseThrow(() -> new FileNotFoundException(id));
	}

	private void deleteQuietly(String storageKey) {
		try {
			blobStorage.delete(storageKey);
		} catch (IOException ignored) {
		}
	}

	private static String sanitizeFileName(String raw) {
		String trimmed = raw.trim();
		if (trimmed.isEmpty() || trimmed.contains("/") || trimmed.contains("\\")
				|| trimmed.contains("..") || trimmed.indexOf('\0') >= 0) {
			throw new FileValidationException("File name must not contain path separators or traversal segments");
		}
		return trimmed;
	}

	private static String buildStorageKey(UUID sessionId, UUID sessionNodeId, String kind, String name) {
		if ("tracker".equals(kind) && sessionNodeId != null) {
			String fileName = name.endsWith(".csv.gz") || name.contains(".") ? name : name + ".csv.gz";
			return "sessions/" + sessionId + "/nodes/" + sessionNodeId + "/trackers/" + fileName;
		}
		return "sessions/" + sessionId + "/other/" + name;
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	public record RegisterFileOutcome(FileResponse file, boolean created) {
	}

	public record FileDownload(FileResponse metadata, InputStream stream) {
	}

}
