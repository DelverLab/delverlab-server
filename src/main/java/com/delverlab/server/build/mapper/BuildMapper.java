package com.delverlab.server.build.mapper;

import com.delverlab.server.build.dto.BuildResponse;
import com.delverlab.server.build.entity.BuildEntity;
import org.springframework.stereotype.Component;

@Component
public class BuildMapper {

	public BuildResponse toResponse(BuildEntity entity) {
		return new BuildResponse(
				entity.getId(),
				entity.getTemplateId(),
				entity.getSchemaVersionId(),
				entity.getVersion(),
				entity.getPlatform(),
				entity.getUploadedAt()
		);
	}

}
