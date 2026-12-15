package com.delverlab.server.device.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.device.dto.CreateDeviceRequest;
import com.delverlab.server.device.dto.DeviceResponse;
import com.delverlab.server.device.dto.UpdateDeviceRequest;
import com.delverlab.server.device.entity.DeviceEntity;
import com.delverlab.server.device.exception.DeviceConflictException;
import com.delverlab.server.device.exception.DeviceNotFoundException;
import com.delverlab.server.device.mapper.DeviceMapper;
import com.delverlab.server.device.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeviceService {

	private final DeviceRepository deviceRepository;
	private final DeviceMapper deviceMapper;

	@Transactional
	public DeviceResponse create(CreateDeviceRequest request) {
		String name = request.name().trim();
		if (deviceRepository.existsByName(name)) {
			throw new DeviceConflictException(name);
		}
		DeviceEntity entity = new DeviceEntity(name, blankToNull(request.platform()));
		return deviceMapper.toResponse(deviceRepository.save(entity));
	}

	@Transactional(readOnly = true)
	public List<DeviceResponse> list() {
		return deviceRepository.findAllByOrderByNameAsc().stream()
				.map(deviceMapper::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public DeviceResponse getById(UUID id) {
		return deviceMapper.toResponse(findEntityOrThrow(id));
	}

	@Transactional(readOnly = true)
	public void requireExists(UUID id) {
		if (!deviceRepository.existsById(id)) {
			throw new DeviceNotFoundException(id);
		}
	}

	@Transactional
	public DeviceResponse update(UUID id, UpdateDeviceRequest request) {
		DeviceEntity entity = findEntityOrThrow(id);
		if (request.name() != null) {
			String name = request.name().trim();
			if (!name.isEmpty()) {
				if (deviceRepository.existsByNameAndIdNot(name, id)) {
					throw new DeviceConflictException(name);
				}
				entity.setName(name);
			}
		}
		if (request.platform() != null) {
			entity.setPlatform(blankToNull(request.platform()));
		}
		return deviceMapper.toResponse(deviceRepository.save(entity));
	}

	@Transactional
	public void delete(UUID id) {
		DeviceEntity entity = findEntityOrThrow(id);
		deviceRepository.delete(entity);
	}

	private DeviceEntity findEntityOrThrow(UUID id) {
		return deviceRepository.findById(id)
				.orElseThrow(() -> new DeviceNotFoundException(id));
	}

	private static String blankToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

}
