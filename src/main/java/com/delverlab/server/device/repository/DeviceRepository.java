package com.delverlab.server.device.repository;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.device.entity.DeviceEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceRepository extends JpaRepository<DeviceEntity, UUID> {

	List<DeviceEntity> findAllByOrderByNameAsc();

	boolean existsByName(String name);

	boolean existsByNameAndIdNot(String name, UUID id);

}
