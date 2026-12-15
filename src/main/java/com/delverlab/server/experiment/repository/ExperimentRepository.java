package com.delverlab.server.experiment.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.experiment.entity.ExperimentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExperimentRepository extends JpaRepository<ExperimentEntity, UUID> {

	List<ExperimentEntity> findAllByOrderByCreatedAtDesc();

	List<ExperimentEntity> findByTemplateIdOrderByCreatedAtDesc(UUID templateId);

}
