package com.delverlab.server.design.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.delverlab.server.design.entity.DesignFactorEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignFactorRepository extends JpaRepository<DesignFactorEntity, UUID> {

	List<DesignFactorEntity> findByNodeIdIn(Collection<UUID> nodeIds);

	List<DesignFactorEntity> findByNodeId(UUID nodeId);

	Optional<DesignFactorEntity> findByNodeIdAndVariableId(UUID nodeId, UUID variableId);

}
