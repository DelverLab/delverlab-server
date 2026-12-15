package com.delverlab.server.schema.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.entity.SchemaVersionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Component
@RequiredArgsConstructor
public class SchemaHashCalculator {

	private final ObjectMapper objectMapper;

	public String computeHash(SchemaVersionEntity schemaVersion, List<SchemaVariableResponse> variables) {
		ObjectNode root = objectMapper.createObjectNode();
		root.put("templateId", schemaVersion.getTemplateId().toString());
		root.put("version", schemaVersion.getVersion());
		if (schemaVersion.getExpectedLevels() == null) {
			root.putNull("expectedLevels");
		} else {
			ArrayNode levels = root.putArray("expectedLevels");
			for (String level : schemaVersion.getExpectedLevels()) {
				levels.add(level);
			}
		}
		ArrayNode varsNode = root.putArray("variables");
		for (SchemaVariableResponse variable : variables) {
			ObjectNode varNode = objectMapper.createObjectNode();
			varNode.put("variableId", variable.variableId().toString());
			varNode.put("key", variable.key());
			varNode.put("kind", variable.kind().value());
			varNode.put("dataType", variable.dataType().value());
			varNode.put("unit", variable.unit());
			varNode.put("owner", variable.owner().value());
			varNode.put("required", variable.required());
			varNode.set("defaultValue", canonicalize(variable.defaultValue()));
			varNode.set("constraints", canonicalize(variable.constraints()));
			varsNode.add(varNode);
		}
		JsonNode canonical = canonicalize(root);
		String payload = objectMapper.writeValueAsString(canonical);
		return sha256Hex(payload);
	}

	private JsonNode canonicalize(JsonNode node) {
		if (node == null || node.isNull()) {
			return objectMapper.nullNode();
		}
		if (node.isObject()) {
			TreeMap<String, JsonNode> sorted = new TreeMap<>();
			for (Map.Entry<String, JsonNode> entry : node.properties()) {
				sorted.put(entry.getKey(), canonicalize(entry.getValue()));
			}
			ObjectNode result = objectMapper.createObjectNode();
			sorted.forEach(result::set);
			return result;
		}
		if (node.isArray()) {
			ArrayNode result = objectMapper.createArrayNode();
			for (JsonNode item : node) {
				result.add(canonicalize(item));
			}
			return result;
		}
		return node;
	}

	private static String sha256Hex(String input) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 unavailable", ex);
		}
	}

}
