package com.delverlab.server.session.service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Component
public class SessionEventPublisher {

	private static final long DEFAULT_TIMEOUT_MS = 30L * 60L * 1000L;

	private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

	public SseEmitter subscribe() {
		SseEmitter emitter = new SseEmitter(DEFAULT_TIMEOUT_MS);
		emitters.add(emitter);
		emitter.onCompletion(() -> emitters.remove(emitter));
		emitter.onTimeout(() -> {
			emitters.remove(emitter);
			emitter.complete();
		});
		emitter.onError(ex -> emitters.remove(emitter));
		try {
			emitter.send(SseEmitter.event()
					.name("connected")
					.data(Map.of("timestamp", Instant.now().toString())));
		} catch (IOException ex) {
			emitters.remove(emitter);
		}
		return emitter;
	}

	public void publish(String eventName, UUID sessionId, Map<String, Object> details) {
		if (emitters.isEmpty()) {
			return;
		}
		Map<String, Object> payload = Map.of(
				"type", eventName,
				"sessionId", sessionId.toString(),
				"timestamp", Instant.now().toString(),
				"details", details
		);
		for (SseEmitter emitter : emitters) {
			try {
				emitter.send(SseEmitter.event().name(eventName).data(payload));
			} catch (IOException | IllegalStateException ex) {
				log.debug("Removing closed SSE emitter: {}", ex.getMessage());
				emitters.remove(emitter);
			}
		}
	}

}
