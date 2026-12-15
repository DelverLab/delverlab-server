package com.delverlab.server.session.dto;

public record IngestResultResponse(
		int nodesInserted,
		int valuesInserted,
		int eventsInserted
) {
}
