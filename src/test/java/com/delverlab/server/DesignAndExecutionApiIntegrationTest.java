package com.delverlab.server;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class DesignAndExecutionApiIntegrationTest {

	@LocalServerPort
	int port;

	@Autowired
	ObjectMapper objectMapper;

	private final HttpClient client = HttpClient.newHttpClient();

	@Test
	void fullExperimentDesignPlanSessionFileAndExportLifecycle() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);

		// 1. Setup Definitions: template, variables, schema v1 + v2, builds v1 + v2
		String templateId = json(assertStatus(201, send("POST", "/api/v1/templates",
				"{\"key\":\"pnp_" + suffix + "\",\"name\":\"Pick and Place\"}"))).get("id").stringValue();

		String varObject = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"object\",\"kind\":\"parameter\",\"dataType\":\"enum\"}"))).get("id").stringValue();
		String varTableHeight = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"table_height\",\"kind\":\"parameter\",\"dataType\":\"float\",\"unit\":\"m\"}"))).get("id").stringValue();
		String varTimeLimit = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"time_limit\",\"kind\":\"parameter\",\"dataType\":\"int\",\"unit\":\"s\"}"))).get("id").stringValue();
		String varCorrect = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"correct\",\"kind\":\"result\",\"dataType\":\"bool\"}"))).get("id").stringValue();
		String varGrabTime = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"grab_time\",\"kind\":\"result\",\"dataType\":\"float\",\"unit\":\"s\"}"))).get("id").stringValue();
		String varUnused = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"unused_var\",\"kind\":\"result\",\"dataType\":\"int\"}"))).get("id").stringValue();

		String schemaV1 = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/schemas",
				"{\"expectedLevels\":[\"session\",\"phase\",\"trial\"]}"))).get("id").stringValue();
		assertStatus(200, send("PUT", "/api/v1/schemas/" + schemaV1 + "/variables/" + varObject,
				"{\"owner\":\"server\",\"required\":true,\"defaultValue\":\"cube\",\"constraints\":{\"values\":[\"cube\",\"sphere\"]}}"));
		assertStatus(200, send("PUT", "/api/v1/schemas/" + schemaV1 + "/variables/" + varTableHeight,
				"{\"owner\":\"server\",\"defaultValue\":0.85,\"constraints\":{\"min\":0.5,\"max\":1.5}}"));
		assertStatus(200, send("PUT", "/api/v1/schemas/" + schemaV1 + "/variables/" + varTimeLimit,
				"{\"owner\":\"server\",\"defaultValue\":15,\"constraints\":{\"min\":0,\"max\":60}}"));
		assertStatus(200, send("PUT", "/api/v1/schemas/" + schemaV1 + "/variables/" + varCorrect,
				"{\"owner\":\"runtime\",\"required\":true}"));
		assertStatus(200, send("PUT", "/api/v1/schemas/" + schemaV1 + "/variables/" + varGrabTime,
				"{\"owner\":\"runtime\"}"));
		assertStatus(200, send("POST", "/api/v1/schemas/" + schemaV1 + "/publish", ""));

		String schemaV2 = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/schemas",
				"{\"basedOnSchemaVersionId\":\"" + schemaV1 + "\"}"))).get("id").stringValue();
		assertStatus(200, send("POST", "/api/v1/schemas/" + schemaV2 + "/publish", ""));

		String buildV1 = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV1 + "\",\"version\":\"1.0.0\",\"platform\":\"android-quest\"}"))).get("id").stringValue();
		String buildV2 = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV2 + "\",\"version\":\"2.0.0\",\"platform\":\"android-quest\"}"))).get("id").stringValue();

		// 2. Experiment, Participants, Device
		String expId = json(assertStatus(201, send("POST", "/api/v1/templates/" + templateId + "/experiments",
				"{\"name\":\"Lab Study 1\"}"))).get("id").stringValue();
		String part1 = json(assertStatus(201, send("POST", "/api/v1/experiments/" + expId + "/participants",
				"{\"code\":\"P001\"}"))).get("id").stringValue();
		String part2 = json(assertStatus(201, send("POST", "/api/v1/experiments/" + expId + "/participants",
				"{\"code\":\"P002\"}"))).get("id").stringValue();
		assertStatus(409, send("POST", "/api/v1/experiments/" + expId + "/participants", "{\"code\":\"P001\"}"));

		String deviceId = json(assertStatus(201, send("POST", "/api/v1/devices",
				"{\"name\":\"Quest-" + suffix + "\",\"platform\":\"android-quest\"}"))).get("id").stringValue();

		// 3. Design v1: levels, conditions, nodes, values, factors, cascade, clone, lock, activate
		String designV1 = json(assertStatus(201, send("POST", "/api/v1/experiments/" + expId + "/designs",
				"{\"schemaVersionId\":\"" + schemaV1 + "\"}"))).get("id").stringValue();

		String lvlSession = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/levels",
				"{\"depth\":0,\"name\":\"session\"}"))).get("id").stringValue();
		String lvlPhase = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/levels",
				"{\"depth\":1,\"name\":\"phase\"}"))).get("id").stringValue();
		String lvlTrial = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/levels",
				"{\"depth\":2,\"name\":\"trial\"}"))).get("id").stringValue();

		String condA = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/conditions",
				"{\"key\":\"A\",\"targetCount\":5}"))).get("id").stringValue();
		String condB = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/conditions",
				"{\"key\":\"B\",\"targetCount\":5}"))).get("id").stringValue();

		String rootNode = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/nodes",
				"{\"levelId\":\"" + lvlSession + "\",\"name\":\"Session\",\"childOrdering\":\"counterbalance\"}"))).get("id").stringValue();
		String phaseNoP = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/nodes",
				"{\"parentId\":\"" + rootNode + "\",\"levelId\":\"" + lvlPhase + "\",\"position\":0,\"name\":\"No pressure\",\"childOrdering\":\"random\"}"))).get("id").stringValue();
		String phaseP = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/nodes",
				"{\"parentId\":\"" + rootNode + "\",\"levelId\":\"" + lvlPhase + "\",\"position\":1,\"name\":\"Pressure\",\"childOrdering\":\"random\"}"))).get("id").stringValue();
		String trialNoP = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/nodes",
				"{\"parentId\":\"" + phaseNoP + "\",\"levelId\":\"" + lvlTrial + "\",\"name\":\"Trial\",\"repetitions\":2}"))).get("id").stringValue();
		String trialP = json(assertStatus(201, send("POST", "/api/v1/designs/" + designV1 + "/nodes",
				"{\"parentId\":\"" + phaseP + "\",\"levelId\":\"" + lvlTrial + "\",\"name\":\"Trial\",\"repetitions\":2}"))).get("id").stringValue();

		// Set cascading values (general + condition-specific) and factors
		assertStatus(200, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + rootNode + "/values",
				"{\"variableId\":\"" + varTableHeight + "\",\"value\":0.9}"));
		assertStatus(200, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + rootNode + "/values",
				"{\"conditionId\":\"" + condB + "\",\"variableId\":\"" + varTableHeight + "\",\"value\":1.1}"));
		assertStatus(200, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + phaseP + "/values",
				"{\"variableId\":\"" + varTimeLimit + "\",\"value\":5}"));
		// Setting result variable in design -> 400
		assertStatus(400, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + trialP + "/values",
				"{\"variableId\":\"" + varCorrect + "\",\"value\":true}"));
		assertStatus(200, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + trialNoP + "/factors",
				"{\"variableId\":\"" + varObject + "\",\"levels\":[\"cube\",\"sphere\"]}"));
		assertStatus(200, send("PUT", "/api/v1/designs/" + designV1 + "/nodes/" + trialP + "/factors",
				"{\"variableId\":\"" + varObject + "\",\"levels\":[\"cube\",\"sphere\"]}"));

		// Verify recursive CTE effective values (condition B overrides general 0.9 -> 1.1; phaseP sets time_limit=5; object falls back to default 'cube')
		JsonNode effB = json(assertStatus(200, send("GET",
				"/api/v1/designs/" + designV1 + "/nodes/" + trialP + "/effective-values?conditionId=" + condB, null)));
		assertEquals(3, effB.size());
		for (JsonNode item : effB) {
			switch (item.get("key").stringValue()) {
				case "table_height" -> {
					assertEquals(1.1, item.get("value").asDouble());
					assertEquals("server", item.get("source").stringValue());
				}
				case "time_limit" -> assertEquals(5, item.get("value").asInt());
				case "object" -> {
					assertEquals("cube", item.get("value").stringValue());
					assertEquals("default", item.get("source").stringValue());
				}
			}
		}

		// Clone design v1 -> v2
		JsonNode designV2 = json(assertStatus(201, send("POST", "/api/v1/experiments/" + expId + "/designs",
				"{\"basedOnId\":\"" + designV1 + "\"}")));
		assertEquals(2, designV2.get("version").asInt());
		assertEquals(3, designV2.get("levels").size());
		assertEquals(5, designV2.get("nodes").size());

		// Cannot activate unlocked design
		assertStatus(409, send("POST", "/api/v1/designs/" + designV1 + "/activate", ""));

		// Lock & activate design v1
		JsonNode locked = json(assertStatus(200, send("POST", "/api/v1/designs/" + designV1 + "/lock", "")));
		assertTrue(locked.get("locked").asBoolean());
		// Editing locked design -> 409
		assertStatus(409, send("POST", "/api/v1/designs/" + designV1 + "/conditions", "{\"key\":\"C\"}"));

		JsonNode activatedExp = json(assertStatus(200, send("POST", "/api/v1/designs/" + designV1 + "/activate", "")));
		assertEquals(designV1, activatedExp.get("activeDesignVersionId").stringValue());

		// 4. Preview deterministic plan
		String previewBody = "{\"designVersionId\":\"" + designV1 + "\",\"conditionId\":\"" + condB + "\",\"seed\":42,\"participantIndex\":0}";
		String plan1 = assertStatus(200, send("POST", "/api/v1/plans/preview", previewBody)).body();
		String plan2 = assertStatus(200, send("POST", "/api/v1/plans/preview", previewBody)).body();
		assertEquals(plan1, plan2);
		assertEquals(8, objectMapper.readTree(plan1).get("leafCount").asInt());

		// 5. Sessions: runnable rule, active design resolution, balanced assignment, idempotency
		// Incompatible buildV2 with designV1 -> 409
		assertStatus(409, send("POST", "/api/v1/sessions",
				"{\"buildId\":\"" + buildV2 + "\",\"designVersionId\":\"" + designV1 + "\",\"planSource\":\"live\"}"));

		UUID session1Id = UUID.randomUUID();
		JsonNode session1 = json(assertStatus(201, send("POST", "/api/v1/sessions", """
				{
				  "id": "%s",
				  "buildId": "%s",
				  "experimentId": "%s",
				  "participantId": "%s",
				  "deviceId": "%s",
				  "planSource": "live",
				  "seed": 1001
				}
				""".formatted(session1Id, buildV1, expId, part1, deviceId))));
		assertEquals(designV1, session1.get("designVersionId").stringValue());
		assertEquals(condA, session1.get("conditionId").stringValue());
		assertNotNull(session1.get("plan").get("roots"));

		// Idempotent retry on same device-generated session ID -> 200
		assertStatus(200, send("POST", "/api/v1/sessions", """
				{
				  "id": "%s",
				  "buildId": "%s",
				  "experimentId": "%s",
				  "planSource": "live"
				}
				""".formatted(session1Id, buildV1, expId)));

		// Second session automatically balanced to condition B
		JsonNode session2 = json(assertStatus(201, send("POST", "/api/v1/sessions", """
				{
				  "buildId": "%s",
				  "designVersionId": "%s",
				  "participantId": "%s",
				  "planSource": "ticket"
				}
				""".formatted(buildV1, designV1, part2))));
		assertEquals(condB, session2.get("conditionId").stringValue());
		assertNotEquals(session1.get("conditionId").stringValue(), session2.get("conditionId").stringValue());

		// Build-owned session without design
		assertStatus(201, send("POST", "/api/v1/sessions",
				"{\"buildId\":\"" + buildV1 + "\",\"planSource\":\"build\"}"));

		// 6. Idempotent batch ingestion (child node listed BEFORE parent to test topological order)
		UUID snRoot = UUID.randomUUID();
		UUID snPhase = UUID.randomUUID();
		UUID snTrial = UUID.randomUUID();
		UUID evtId = UUID.randomUUID();
		String ingestPayload = """
				{
				  "startedAt": "2026-12-14T10:00:00Z",
				  "endedAt": "2026-12-14T10:15:00Z",
				  "nodes": [
				    {"id": "%s", "parentId": "%s", "designNodeId": "%s", "levelName": "trial", "name": "Trial 1", "position": 0},
				    {"id": "%s", "parentId": "%s", "designNodeId": "%s", "levelName": "phase", "name": "Pressure", "position": 0},
				    {"id": "%s", "designNodeId": "%s", "levelName": "session", "name": "Session", "position": 0}
				  ],
				  "values": [
				    {"sessionNodeId": "%s", "variableId": "%s", "value": "cube", "source": "server"},
				    {"sessionNodeId": "%s", "variableId": "%s", "value": 5, "source": "server"},
				    {"sessionNodeId": "%s", "variableId": "%s", "value": true, "source": "runtime"},
				    {"sessionNodeId": "%s", "variableId": "%s", "value": 1.42, "source": "runtime", "recordedAt": "2026-12-14T10:05:00Z"}
				  ],
				  "events": [
				    {"id": "%s", "sessionNodeId": "%s", "kind": "grab", "data": {"hand": "right"}, "at": "2026-12-14T10:04:58Z"}
				  ]
				}
				""".formatted(
				snTrial, snPhase, trialP,
				snPhase, snRoot, phaseP,
				snRoot, rootNode,
				snTrial, varObject,
				snTrial, varTimeLimit,
				snTrial, varCorrect,
				snTrial, varGrabTime,
				evtId, snTrial
		);

		JsonNode ingest1 = json(assertStatus(200, send("POST", "/api/v1/sessions/" + session1Id + "/ingest", ingestPayload)));
		assertEquals(3, ingest1.get("nodesInserted").asInt());
		assertEquals(4, ingest1.get("valuesInserted").asInt());
		assertEquals(1, ingest1.get("eventsInserted").asInt());

		// Re-ingesting exact same batch -> idempotent (0 inserted)
		JsonNode ingest2 = json(assertStatus(200, send("POST", "/api/v1/sessions/" + session1Id + "/ingest", ingestPayload)));
		assertEquals(0, ingest2.get("nodesInserted").asInt());
		assertEquals(0, ingest2.get("valuesInserted").asInt());
		assertEquals(0, ingest2.get("eventsInserted").asInt());

		// Variable not in build schema -> 400
		assertStatus(400, send("POST", "/api/v1/sessions/" + session1Id + "/values",
				"[{\"sessionNodeId\":\"" + snTrial + "\",\"variableId\":\"" + varUnused + "\",\"value\":1,\"source\":\"runtime\"}]"));

		// Verify generated columns valueNum & valueText populated by PostgreSQL
		JsonNode recordedValues = json(assertStatus(200, send("GET", "/api/v1/sessions/" + session1Id + "/values", null)));
		assertEquals(4, recordedValues.size());
		boolean foundNum = false;
		boolean foundText = false;
		for (JsonNode rv : recordedValues) {
			if ("grab_time".equals(rv.get("variableKey").stringValue())) {
				assertEquals(1.42, rv.get("valueNum").asDouble(), 0.0001);
				foundNum = true;
			}
			if ("object".equals(rv.get("variableKey").stringValue())) {
				assertEquals("cube", rv.get("valueText").stringValue());
				foundText = true;
			}
		}
		assertTrue(foundNum && foundText);

		// 7. Files: register, reject mismatched SHA-256, upload valid content, download
		byte[] trackerBytes = "t,x,y,z\n0.0,1.0,2.0,3.0\n".getBytes(StandardCharsets.UTF_8);
		String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(trackerBytes));
		UUID fileId = UUID.randomUUID();

		JsonNode registeredFile = json(assertStatus(201, send("POST", "/api/v1/sessions/" + session1Id + "/files", """
				{
				  "id": "%s",
				  "sessionNodeId": "%s",
				  "kind": "tracker",
				  "name": "head.csv",
				  "contentType": "text/csv",
				  "sizeBytes": %d,
				  "sha256": "%s"
				}
				""".formatted(fileId, snTrial, trackerBytes.length, sha256))));
		assertEquals("pending", registeredFile.get("status").stringValue());
		assertTrue(registeredFile.get("storageKey").stringValue().endsWith("/trackers/head.csv"));

		// Wrong checksum -> 400 and still pending
		assertStatus(400, sendBytes("PUT", "/api/v1/files/" + fileId + "/content", "corrupted".getBytes(StandardCharsets.UTF_8), "text/csv"));
		assertEquals("pending", json(assertStatus(200, send("GET", "/api/v1/files/" + fileId, null))).get("status").stringValue());

		// Valid upload -> complete
		JsonNode completedFile = json(assertStatus(200, sendBytes("PUT", "/api/v1/files/" + fileId + "/content", trackerBytes, "text/csv")));
		assertEquals("complete", completedFile.get("status").stringValue());

		HttpResponse<byte[]> downloaded = sendBinary("GET", "/api/v1/files/" + fileId + "/content");
		assertEquals(200, downloaded.statusCode());
		assertEquals(new String(trackerBytes, StandardCharsets.UTF_8), new String(downloaded.body(), StandardCharsets.UTF_8));

		// 8. Exports: JSON leaves, wide CSV, and session ZIP bundle
		JsonNode leavesJson = json(assertStatus(200, send("GET", "/api/v1/exports/leaves.json?sessionId=" + session1Id, null)));
		assertEquals(1, leavesJson.size());
		assertEquals("P001", leavesJson.get(0).get("participant").stringValue());
		assertEquals("A", leavesJson.get(0).get("condition").stringValue());
		assertEquals("Pressure", leavesJson.get(0).get("parentName").stringValue());
		assertEquals("cube", leavesJson.get(0).get("params").get("object").stringValue());
		assertTrue(leavesJson.get(0).get("results").get("correct").asBoolean());

		String csv = assertStatus(200, send("GET", "/api/v1/exports/leaves.csv?experimentId=" + expId, null)).body();
		assertTrue(csv.contains("param.object,param.time_limit,result.correct,result.grab_time"));
		assertTrue(csv.contains("P001,A,Pressure,1,live,cube,5,true,1.42"));

		HttpResponse<byte[]> zipRes = sendBinary("GET", "/api/v1/exports/sessions/" + session1Id + ".zip");
		assertEquals(200, zipRes.statusCode());
		Set<String> zipEntries = new HashSet<>();
		try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipRes.body()))) {
			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null) {
				zipEntries.add(entry.getName());
			}
		}
		assertTrue(zipEntries.contains("session.json"));
		assertTrue(zipEntries.contains("nodes.json"));
		assertTrue(zipEntries.contains("values.json"));
		assertTrue(zipEntries.contains("events.json"));
		assertTrue(zipEntries.contains("leaves.csv"));
		assertTrue(zipEntries.contains("files.json"));
		assertTrue(zipEntries.contains("blobs/" + registeredFile.get("storageKey").stringValue()));

		// Delete file cleans up metadata + blob
		assertStatus(204, send("DELETE", "/api/v1/files/" + fileId, null));
		assertStatus(404, send("GET", "/api/v1/files/" + fileId, null));

		// OpenAPI spec exposes all domain paths
		JsonNode openApi = json(assertStatus(200, send("GET", "/v3/api-docs", null)));
		assertFalse(openApi.get("paths").isEmpty());
		assertNotNull(openApi.get("paths").get("/api/v1/experiments/{id}"));
		assertNotNull(openApi.get("paths").get("/api/v1/designs/{id}/lock"));
		assertNotNull(openApi.get("paths").get("/api/v1/plans/preview"));
		assertNotNull(openApi.get("paths").get("/api/v1/sessions/{id}/ingest"));
		assertNotNull(openApi.get("paths").get("/api/v1/files/{id}/content"));
		assertNotNull(openApi.get("paths").get("/api/v1/exports/leaves.csv"));
	}

	private HttpResponse<String> send(String method, String path, String body) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
		if (body != null) {
			builder.header("Content-Type", "application/json")
					.method(method, HttpRequest.BodyPublishers.ofString(body));
		} else {
			builder.method(method, HttpRequest.BodyPublishers.noBody());
		}
		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> sendBytes(String method, String path, byte[] body, String contentType) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.header("Content-Type", contentType)
				.method(method, HttpRequest.BodyPublishers.ofByteArray(body))
				.build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<byte[]> sendBinary(String method, String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.method(method, HttpRequest.BodyPublishers.noBody())
				.build();
		return client.send(request, HttpResponse.BodyHandlers.ofByteArray());
	}

	private static HttpResponse<String> assertStatus(int expected, HttpResponse<String> response) {
		assertEquals(expected, response.statusCode(), () -> "Unexpected body: " + response.body());
		return response;
	}

	private JsonNode json(HttpResponse<String> response) {
		return objectMapper.readTree(response.body());
	}

}
