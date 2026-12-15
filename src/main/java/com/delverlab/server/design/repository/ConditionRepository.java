package com.delverlab.server.design.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.entity.ConditionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConditionRepository extends JpaRepository<ConditionEntity, UUID> {

	List<ConditionEntity> findByDesignVersionIdOrderByKeyAsc(UUID designVersionId);

	boolean existsByDesignVersionIdAndKey(UUID designVersionId, String key);

}
