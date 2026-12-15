package com.delverlab.server.file.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.file.entity.FileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileRepository extends JpaRepository<FileEntity, UUID> {

	List<FileEntity> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);

	boolean existsByStorageKey(String storageKey);

}
