package com.delverlab.server.participant.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.experiment.service.ExperimentService;
import com.delverlab.server.participant.dto.CreateParticipantRequest;
import com.delverlab.server.participant.dto.ParticipantResponse;
import com.delverlab.server.participant.entity.ParticipantEntity;
import com.delverlab.server.participant.exception.ParticipantConflictException;
import com.delverlab.server.participant.exception.ParticipantNotFoundException;
import com.delverlab.server.participant.mapper.ParticipantMapper;
import com.delverlab.server.participant.repository.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ParticipantService {

	private final ParticipantRepository participantRepository;
	private final ParticipantMapper participantMapper;
	private final ExperimentService experimentService;

	@Transactional
	public ParticipantResponse create(UUID experimentId, CreateParticipantRequest request) {
		experimentService.requireExists(experimentId);
		String code = request.code().trim();
		if (participantRepository.existsByExperimentIdAndCode(experimentId, code)) {
			throw new ParticipantConflictException(code);
		}
		ParticipantEntity entity = new ParticipantEntity(experimentId, code);
		return participantMapper.toResponse(participantRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<ParticipantResponse> listByExperiment(UUID experimentId) {
		experimentService.requireExists(experimentId);
		return participantRepository.findByExperimentIdOrderByCodeAsc(experimentId).stream()
				.map(participantMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public ParticipantResponse getById(UUID id) {
		return participantMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional
	public void delete(UUID id) {
		ParticipantEntity entity = findEntityOrThrow(id);
		participantRepository.delete(entity);
	}

	private ParticipantEntity findEntityOrThrow(UUID id) {
		return participantRepository.findById(id)
				.orElseThrow(() -> new ParticipantNotFoundException(id));
	}

}
