package com.delverlab.server.variable.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.variable.entity.VariableEntity;
import com.delverlab.server.variable.model.VariableKind;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VariableRepository extends JpaRepository<VariableEntity, UUID> {

	boolean existsByTemplateIdAndKeyAndKind(UUID templateId, String key, VariableKind kind);

	List<VariableEntity> findByTemplateIdOrderByKindAscKeyAsc(UUID templateId);

	List<VariableEntity> findByTemplateIdAndKindOrderByKeyAsc(UUID templateId, VariableKind kind);

	List<VariableEntity> findAllByIdIn(Collection<UUID> ids);

}
