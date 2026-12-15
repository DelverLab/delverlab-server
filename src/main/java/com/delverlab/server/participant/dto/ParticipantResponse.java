package com.delverlab.server.participant.dto;

import java.util.UUID;

public record ParticipantResponse(
		UUID id,
		UUID experimentId,
		String code
) {
}
