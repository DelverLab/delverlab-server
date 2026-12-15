package com.delverlab.server.design.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.delverlab.server.design.entity.DesignValueEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignValueRepository extends JpaRepository<DesignValueEntity, UUID> {

	List<DesignValueEntity> findByNodeIdIn(Collection<UUID> nodeIds);

	List<DesignValueEntity> findByNodeId(UUID nodeId);

	Optional<DesignValueEntity> findByNodeIdAndConditionIdIsNullAndVariableId(UUID nodeId, UUID variableId);

	Optional<DesignValueEntity> findByNodeIdAndConditionIdAndVariableId(
			UUID nodeId, UUID conditionId, UUID variableId);

}
