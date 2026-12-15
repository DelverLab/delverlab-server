package com.delverlab.server.design.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.entity.DesignNodeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignNodeRepository extends JpaRepository<DesignNodeEntity, UUID> {

	List<DesignNodeEntity> findByDesignVersionIdOrderByPositionAscIdAsc(UUID designVersionId);

	boolean existsByLevelId(UUID levelId);

}
