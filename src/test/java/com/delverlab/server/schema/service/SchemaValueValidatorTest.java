package com.delverlab.server.schema.service;

import com.delverlab.server.schema.exception.SchemaValidationException;
import com.delverlab.server.variable.model.DataType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SchemaValueValidatorTest {

	private final ObjectMapper objectMapper = new ObjectMapper();
	private final SchemaValueValidator validator = new SchemaValueValidator();

	@Test
	void validatesIntConstraintsAndValues() throws Exception {
		var constraints = objectMapper.readTree("{\"min\": 0, \"max\": 30}");
		assertDoesNotThrow(() -> validator.validateConstraints(DataType.INT, constraints));
		assertDoesNotThrow(() -> validator.validateValue(DataType.INT, objectMapper.readTree("15"), constraints));

		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.INT, objectMapper.readTree("-1"), constraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.INT, objectMapper.readTree("31"), constraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.INT, objectMapper.readTree("1.5"), constraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.INT, objectMapper.readTree("{\"min\": 10, \"max\": 5}")));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.INT, objectMapper.readTree("{\"min\": 1.5}")));
	}

	@Test
	void validatesFloatConstraintsAndValues() throws Exception {
		var constraints = objectMapper.readTree("{\"min\": 0.5, \"max\": 2.5}");
		assertDoesNotThrow(() -> validator.validateConstraints(DataType.FLOAT, constraints));
		assertDoesNotThrow(() -> validator.validateValue(DataType.FLOAT, objectMapper.readTree("2"), constraints));
		assertDoesNotThrow(() -> validator.validateValue(DataType.FLOAT, objectMapper.readTree("1.25"), constraints));

		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.FLOAT, objectMapper.readTree("0.4"), constraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.FLOAT, objectMapper.readTree("\"1.0\""), constraints));
	}

	@Test
	void validatesEnumConstraintsAndValues() throws Exception {
		var constraints = objectMapper.readTree("{\"values\": [\"cube\", \"sphere\"]}");
		assertDoesNotThrow(() -> validator.validateConstraints(DataType.ENUM, constraints));
		assertDoesNotThrow(() -> validator.validateValue(DataType.ENUM, objectMapper.readTree("\"cube\""), constraints));

		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.ENUM, null));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.ENUM, objectMapper.readTree("{\"values\": []}")));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.ENUM, objectMapper.readTree("{\"values\": [\"a\", \"a\"]}")));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.ENUM, objectMapper.readTree("\"cone\""), constraints));
	}

	@Test
	void validatesTextBoolVector3AndJson() throws Exception {
		var textConstraints = objectMapper.readTree("{\"minLength\": 2, \"maxLength\": 5, \"pattern\": \"^[a-z]+$\"}");
		assertDoesNotThrow(() -> validator.validateConstraints(DataType.TEXT, textConstraints));
		assertDoesNotThrow(() -> validator.validateValue(DataType.TEXT, objectMapper.readTree("\"abc\""), textConstraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.TEXT, objectMapper.readTree("\"a\""), textConstraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.TEXT, objectMapper.readTree("\"ABC\""), textConstraints));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.TEXT, objectMapper.readTree("{\"pattern\": \"[invalid\"}")));

		assertDoesNotThrow(() -> validator.validateValue(DataType.BOOL, objectMapper.readTree("true"), null));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.BOOL, objectMapper.readTree("\"true\""), null));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateConstraints(DataType.BOOL, objectMapper.readTree("{\"min\": 0}")));

		assertDoesNotThrow(() -> validator.validateValue(DataType.VECTOR3, objectMapper.readTree("{\"x\": 1, \"y\": 2.5, \"z\": -3}"), null));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.VECTOR3, objectMapper.readTree("{\"x\": 1, \"y\": 2}"), null));
		assertThrows(SchemaValidationException.class,
				() -> validator.validateValue(DataType.VECTOR3, objectMapper.readTree("{\"x\": 1, \"y\": 2, \"z\": \"3\"}"), null));

		assertDoesNotThrow(() -> validator.validateValue(DataType.JSON, objectMapper.readTree("{\"nested\": [1, true]}"), null));
	}

}
