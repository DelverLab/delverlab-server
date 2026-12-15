package com.delverlab.server.participant.mapper;

import com.delverlab.server.participant.dto.ParticipantResponse;
import com.delverlab.server.participant.entity.ParticipantEntity;
import org.springframework.stereotype.Component;

@Component
public class ParticipantMapper {

	public ParticipantResponse toResponse(ParticipantEntity entity) {
		return new ParticipantResponse(
				entity.getId(),
				entity.getExperimentId(),
				entity.getCode()
		);
	}

}
