package com.delverlab.server.device.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.device.dto.CreateDeviceRequest;
import com.delverlab.server.device.dto.DeviceResponse;
import com.delverlab.server.device.dto.UpdateDeviceRequest;
import com.delverlab.server.device.service.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Tag(name = "Devices")
@RestController
@RequestMapping("/api/v1/devices")
@RequiredArgsConstructor
public class DeviceController {

	private final DeviceService deviceService;

	@Operation(summary = "Register a device")
	@PostMapping
	public ResponseEntity<DeviceResponse> create(@Valid @RequestBody CreateDeviceRequest request) {
		DeviceResponse created = deviceService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.id())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@Operation(summary = "List registered devices")
	@GetMapping
	public List<DeviceResponse> list() {
		return deviceService.list();
	}

	@Operation(summary = "Get a device by ID")
	@GetMapping("/{id}")
	public DeviceResponse getById(@PathVariable UUID id) {
		return deviceService.getById(id);
	}

	@Operation(summary = "Update a device")
	@PatchMapping("/{id}")
	public DeviceResponse update(
			@PathVariable UUID id,
			@Valid @RequestBody UpdateDeviceRequest request
	) {
		return deviceService.update(id, request);
	}

	@Operation(summary = "Delete a device")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable UUID id) {
		deviceService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
