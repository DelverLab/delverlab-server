package com.delverlab.server.template.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.delverlab.server.template.entity.TemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemplateRepository extends JpaRepository<TemplateEntity, UUID> {

	boolean existsByKey(String key);

	Optional<TemplateEntity> findByKey(String key);

	List<TemplateEntity> findAllByOrderByCreatedAtAsc();

}
