package com.delverlab.server.design.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.entity.DesignVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DesignVersionRepository extends JpaRepository<DesignVersionEntity, UUID> {

	List<DesignVersionEntity> findByExperimentIdOrderByVersionAsc(UUID experimentId);

	@Query("select coalesce(max(d.version), 0) from DesignVersionEntity d where d.experimentId = :experimentId")
	int findMaxVersionByExperimentId(UUID experimentId);

}
