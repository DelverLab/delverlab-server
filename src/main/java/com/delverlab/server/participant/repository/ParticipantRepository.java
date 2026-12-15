package com.delverlab.server.participant.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.participant.entity.ParticipantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantRepository extends JpaRepository<ParticipantEntity, UUID> {

	List<ParticipantEntity> findByExperimentIdOrderByCodeAsc(UUID experimentId);

	boolean existsByExperimentIdAndCode(UUID experimentId, String code);

}
