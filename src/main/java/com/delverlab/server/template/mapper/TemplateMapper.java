package com.delverlab.server.template.mapper;

import com.delverlab.server.template.dto.TemplateResponse;
import com.delverlab.server.template.entity.TemplateEntity;
import org.springframework.stereotype.Component;

@Component
public class TemplateMapper {

	public TemplateResponse toResponse(TemplateEntity entity) {
		return new TemplateResponse(
				entity.getId(),
				entity.getKey(),
				entity.getName(),
				entity.getCreatedAt()
		);
	}

}
