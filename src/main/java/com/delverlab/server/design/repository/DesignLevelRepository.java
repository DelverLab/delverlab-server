package com.delverlab.server.design.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.entity.DesignLevelEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignLevelRepository extends JpaRepository<DesignLevelEntity, UUID> {

	List<DesignLevelEntity> findByDesignVersionIdOrderByDepthAsc(UUID designVersionId);

	boolean existsByDesignVersionIdAndDepth(UUID designVersionId, int depth);

	boolean existsByDesignVersionIdAndName(UUID designVersionId, String name);

}
