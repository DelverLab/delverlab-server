package com.delverlab.server.file.mapper;

import com.delverlab.server.file.dto.FileResponse;
import com.delverlab.server.file.entity.FileEntity;
import org.springframework.stereotype.Component;

@Component
public class FileMapper {

	public FileResponse toResponse(FileEntity entity) {
		return new FileResponse(
				entity.getId(),
				entity.getSessionId(),
				entity.getSessionNodeId(),
				entity.getKind(),
				entity.getName(),
				entity.getStorageKey(),
				entity.getContentType(),
				entity.getSizeBytes(),
				entity.getSha256(),
				entity.getStatus(),
				entity.getCreatedAt()
		);
	}

}
