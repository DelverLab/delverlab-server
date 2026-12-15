package com.delverlab.server.session.mapper;

import com.delverlab.server.session.dto.SessionResponse;
import com.delverlab.server.session.entity.SessionEntity;
import org.springframework.stereotype.Component;

@Component
public class SessionMapper {

	public SessionResponse toResponse(SessionEntity entity) {
		return new SessionResponse(
				entity.getId(),
				entity.getBuildId(),
				entity.getDesignVersionId(),
				entity.getConditionId(),
				entity.getParticipantId(),
				entity.getDeviceId(),
				entity.getPlanSource(),
				entity.getSeed(),
				entity.getPlan(),
				entity.getStartedAt(),
				entity.getEndedAt(),
				entity.getSyncedAt()
		);
	}

}
