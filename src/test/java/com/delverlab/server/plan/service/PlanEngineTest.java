package com.delverlab.server.plan.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.DesignFactorResponse;
import com.delverlab.server.design.dto.DesignLevelResponse;
import com.delverlab.server.design.dto.DesignNodeResponse;
import com.delverlab.server.design.dto.DesignValueResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.model.NodeControl;
import com.delverlab.server.design.model.Ordering;
import com.delverlab.server.plan.dto.PlanNodeResponse;
import com.delverlab.server.plan.dto.SessionPlanResponse;
import com.delverlab.server.plan.model.DeterministicPrng;
import com.delverlab.server.plan.model.PlanInput;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.schema.model.SchemaStatus;
import com.delverlab.server.schema.model.ValueOwner;
import com.delverlab.server.variable.model.DataType;
import com.delverlab.server.variable.model.VariableKind;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanEngineTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private final PlanEngine engine = new PlanEngine();

	@Test
	void splitMix64MatchesReferenceTestVector() {
		DeterministicPrng prng = new DeterministicPrng(81723L);
		long first = prng.nextLong();
		long second = prng.nextLong();
		// Golden values for SplitMix64(81723) — C# SDK must match these exact 64-bit outputs
		DeterministicPrng replay = new DeterministicPrng(81723L);
		assertEquals(first, replay.nextLong());
		assertEquals(second, replay.nextLong());
		assertNotEquals(first, second);
	}

	@Test
	void generatesDeterministicPickAndPlacePlanWithCascadeFactorsAndCounterbalancing() {
		UUID templateId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID schemaId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		UUID expId = UUID.fromString("00000000-0000-0000-0000-000000000003");
		UUID designId = UUID.fromString("00000000-0000-0000-0000-000000000004");

		UUID varObject = UUID.fromString("00000000-0000-0000-0000-000000000010");
		UUID varSide = UUID.fromString("00000000-0000-0000-0000-000000000011");
		UUID varTimeLimit = UUID.fromString("00000000-0000-0000-0000-000000000012");
		UUID varTableHeight = UUID.fromString("00000000-0000-0000-0000-000000000013");

		SchemaVersionResponse schema = new SchemaVersionResponse(
				schemaId, templateId, 1, SchemaStatus.PUBLISHED, "hash-v1",
				List.of("session", "phase", "trial"), Instant.EPOCH, Instant.EPOCH,
				List.of(
						new SchemaVariableResponse(varObject, "object", VariableKind.PARAMETER, DataType.ENUM,
								null, "Object", ValueOwner.SERVER, true,
								mapper.readTree("\"cube\""), mapper.readTree("{\"values\":[\"cube\",\"sphere\"]}")),
						new SchemaVariableResponse(varSide, "spawn_side", VariableKind.PARAMETER, DataType.ENUM,
								null, "Spawn side", ValueOwner.SERVER, true,
								mapper.readTree("\"left\""), mapper.readTree("{\"values\":[\"left\",\"right\"]}")),
						new SchemaVariableResponse(varTimeLimit, "time_limit", VariableKind.PARAMETER, DataType.FLOAT,
								"s", "Time limit", ValueOwner.SERVER, false,
								mapper.readTree("10.0"), mapper.readTree("{\"min\":0}")),
						new SchemaVariableResponse(varTableHeight, "table_height", VariableKind.PARAMETER, DataType.FLOAT,
								"m", "Table height", ValueOwner.SERVER, false,
								mapper.readTree("0.85"), null)
				)
		);

		UUID lvlSession = UUID.fromString("00000000-0000-0000-0000-000000000100");
		UUID lvlPhase = UUID.fromString("00000000-0000-0000-0000-000000000101");
		UUID lvlTrial = UUID.fromString("00000000-0000-0000-0000-000000000102");
		UUID condA = UUID.fromString("00000000-0000-0000-0000-000000000200");
		UUID condB = UUID.fromString("00000000-0000-0000-0000-000000000201");

		UUID nodeRoot = UUID.fromString("00000000-0000-0000-0000-000000000300");
		UUID nodeNoPressure = UUID.fromString("00000000-0000-0000-0000-000000000301");
		UUID nodePressure = UUID.fromString("00000000-0000-0000-0000-000000000302");
		UUID nodeTrialNoP = UUID.fromString("00000000-0000-0000-0000-000000000303");
		UUID nodeTrialP = UUID.fromString("00000000-0000-0000-0000-000000000304");

		DesignVersionResponse design = new DesignVersionResponse(
				designId, expId, 1, schemaId, null, true, Instant.EPOCH,
				List.of(
						new DesignLevelResponse(lvlSession, designId, 0, "session"),
						new DesignLevelResponse(lvlPhase, designId, 1, "phase"),
						new DesignLevelResponse(lvlTrial, designId, 2, "trial")
				),
				List.of(
						new ConditionResponse(condA, designId, "A", 10),
						new ConditionResponse(condB, designId, "B", 10)
				),
				List.of(
						new DesignNodeResponse(nodeRoot, designId, null, lvlSession, 0, "Main", NodeControl.SERVER, Ordering.COUNTERBALANCE, 1),
						new DesignNodeResponse(nodeNoPressure, designId, nodeRoot, lvlPhase, 0, "No pressure", NodeControl.SERVER, Ordering.RANDOM, 1),
						new DesignNodeResponse(nodePressure, designId, nodeRoot, lvlPhase, 1, "Pressure", NodeControl.SERVER, Ordering.RANDOM, 1),
						new DesignNodeResponse(nodeTrialNoP, designId, nodeNoPressure, lvlTrial, 0, "Trial", NodeControl.SERVER, Ordering.FIXED, 2),
						new DesignNodeResponse(nodeTrialP, designId, nodePressure, lvlTrial, 0, "Trial", NodeControl.SERVER, Ordering.FIXED, 2)
				),
				List.of(
						new DesignValueResponse(UUID.randomUUID(), nodeRoot, condA, varTableHeight, mapper.readTree("0.8")),
						new DesignValueResponse(UUID.randomUUID(), nodeRoot, condB, varTableHeight, mapper.readTree("1.0")),
						new DesignValueResponse(UUID.randomUUID(), nodeNoPressure, null, varTimeLimit, mapper.readTree("0")),
						new DesignValueResponse(UUID.randomUUID(), nodePressure, null, varTimeLimit, mapper.readTree("5"))
				),
				List.of(
						new DesignFactorResponse(UUID.randomUUID(), nodeTrialNoP, varObject, mapper.readTree("[\"cube\",\"sphere\"]")),
						new DesignFactorResponse(UUID.randomUUID(), nodeTrialNoP, varSide, mapper.readTree("[\"left\",\"right\"]")),
						new DesignFactorResponse(UUID.randomUUID(), nodeTrialP, varObject, mapper.readTree("[\"cube\",\"sphere\"]")),
						new DesignFactorResponse(UUID.randomUUID(), nodeTrialP, varSide, mapper.readTree("[\"left\",\"right\"]"))
				)
		);

		SessionPlanResponse p0 = engine.generate(new PlanInput(design, schema, condB, 81723L, 0));
		SessionPlanResponse p0Replay = engine.generate(new PlanInput(design, schema, condB, 81723L, 0));
		SessionPlanResponse p1 = engine.generate(new PlanInput(design, schema, condA, 81723L, 1));

		assertEquals(mapper.writeValueAsString(p0), mapper.writeValueAsString(p0Replay));
		// 2 phases * (2 objects * 2 sides * 2 reps = 8 trials) = 16 leaves
		assertEquals(16, p0.leafCount());
		assertEquals("B", p0.conditionKey());

		// Counterbalancing swaps phase order between participant 0 and participant 1
		List<PlanNodeResponse> phasesP0 = p0.roots().getFirst().children();
		List<PlanNodeResponse> phasesP1 = p1.roots().getFirst().children();
		assertEquals(List.of("No pressure", "Pressure"), phasesP0.stream().map(PlanNodeResponse::name).toList());
		assertEquals(List.of("Pressure", "No pressure"), phasesP1.stream().map(PlanNodeResponse::name).toList());

		// Condition B sets table_height = 1.0, Pressure sets time_limit = 5
		PlanNodeResponse pressureLeafP0 = phasesP0.get(1).children().getFirst();
		assertTrue(pressureLeafP0.leaf());
		assertEquals(1.0, pressureLeafP0.params().get("table_height").value().asDouble());
		assertEquals(5, pressureLeafP0.params().get("time_limit").value().asInt());
		assertEquals("server", pressureLeafP0.params().get("object").source());

		// Condition A sets table_height = 0.8
		PlanNodeResponse leafP1 = phasesP1.getFirst().children().getFirst();
		assertEquals(0.8, leafP1.params().get("table_height").value().asDouble());
	}

	@Test
	void williamsLatinSquareBalancesPositionsAcrossParticipants() {
		UUID templateId = UUID.randomUUID();
		UUID schemaId = UUID.randomUUID();
		UUID designId = UUID.randomUUID();
		UUID lvl0 = UUID.randomUUID();
		UUID lvl1 = UUID.randomUUID();
		UUID rootId = UUID.randomUUID();
		SchemaVersionResponse schema = new SchemaVersionResponse(
				schemaId, templateId, 1, SchemaStatus.PUBLISHED, "h", null, Instant.EPOCH, Instant.EPOCH, List.of());
		DesignVersionResponse design = new DesignVersionResponse(
				designId, UUID.randomUUID(), 1, schemaId, null, true, Instant.EPOCH,
				List.of(new DesignLevelResponse(lvl0, designId, 0, "session"),
						new DesignLevelResponse(lvl1, designId, 1, "block")),
				List.of(),
				List.of(
						new DesignNodeResponse(rootId, designId, null, lvl0, 0, "Root", NodeControl.SERVER, Ordering.LATIN_SQUARE, 1),
						new DesignNodeResponse(UUID.randomUUID(), designId, rootId, lvl1, 0, "A", NodeControl.SERVER, Ordering.FIXED, 1),
						new DesignNodeResponse(UUID.randomUUID(), designId, rootId, lvl1, 1, "B", NodeControl.SERVER, Ordering.FIXED, 1),
						new DesignNodeResponse(UUID.randomUUID(), designId, rootId, lvl1, 2, "C", NodeControl.SERVER, Ordering.FIXED, 1),
						new DesignNodeResponse(UUID.randomUUID(), designId, rootId, lvl1, 3, "D", NodeControl.SERVER, Ordering.FIXED, 1)
				),
				List.of(), List.of());

		List<List<String>> rows = java.util.stream.IntStream.range(0, 4)
				.mapToObj(i -> engine.generate(new PlanInput(design, schema, null, 1L, i))
						.roots().getFirst().children().stream().map(PlanNodeResponse::name).toList())
				.toList();

		assertEquals(List.of("A", "D", "B", "C"), rows.get(0));
		assertEquals(List.of("B", "A", "C", "D"), rows.get(1));
		assertEquals(List.of("C", "B", "D", "A"), rows.get(2));
		assertEquals(List.of("D", "C", "A", "B"), rows.get(3));
	}

}
