package com.delverlab.server.session.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.session.entity.SessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionRepository extends JpaRepository<SessionEntity, UUID> {

	List<SessionEntity> findAllByOrderBySyncedAtDesc();

	long countByDesignVersionId(UUID designVersionId);

}
