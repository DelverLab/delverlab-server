package com.delverlab.server.schema.service;

import java.util.List;
import java.util.UUID;

import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.entity.SchemaVersionEntity;
import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchemaHashCalculatorTest {

	private final ObjectMapper objectMapper = new ObjectMapper();
	private final SchemaHashCalculator calculator = new SchemaHashCalculator(objectMapper);

	@Test
	void producesCanonicalSha256IndependentOfJsonKeyOrder() throws Exception {
		UUID templateId = UUID.fromString("11111111-1111-1111-1111-111111111111");
		UUID varId = UUID.fromString("22222222-2222-2222-2222-222222222222");
		SchemaVersionEntity schema = new SchemaVersionEntity(templateId, 1, List.of("session", "trial"));

		SchemaVariableResponse v1 = new SchemaVariableResponse(
				varId, "time_limit", VariableKind.PARAMETER, DataType.INT, "s", "Time Limit",
				ValueOwner.SERVER, true,
				objectMapper.readTree("10"),
				objectMapper.readTree("{\"min\": 0, \"max\": 30}")
		);
		SchemaVariableResponse v2 = new SchemaVariableResponse(
				varId, "time_limit", VariableKind.PARAMETER, DataType.INT, "s", "Different Cosmetic Label",
				ValueOwner.SERVER, true,
				objectMapper.readTree("10"),
				objectMapper.readTree("{\"max\": 30, \"min\": 0}")
		);
		SchemaVariableResponse v3 = new SchemaVariableResponse(
				varId, "time_limit", VariableKind.PARAMETER, DataType.INT, "s", "Time Limit",
				ValueOwner.SERVER, true,
				objectMapper.readTree("20"),
				objectMapper.readTree("{\"min\": 0, \"max\": 30}")
		);

		String h1 = calculator.computeHash(schema, List.of(v1));
		String h2 = calculator.computeHash(schema, List.of(v2));
		String h3 = calculator.computeHash(schema, List.of(v3));

		assertTrue(h1.matches("^[0-9a-f]{64}$"), h1);
		assertEquals(h1, h2);
		assertNotEquals(h1, h3);
	}

}
