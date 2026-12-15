package com.delverlab.server;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class DefinitionsApiIntegrationTest {

	@LocalServerPort
	int port;

	@Autowired
	ObjectMapper objectMapper;

	private final HttpClient client = HttpClient.newHttpClient();

	@Test
	void fullDefinitionsLifecycle() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		String templateKey = "pick_and_place_" + suffix;

		// 1. Create template
		var createTemplateRes = send("POST", "/api/v1/templates",
				"{\"key\":\"" + templateKey + "\",\"name\":\"Pick and Place\"}");
		assertEquals(201, createTemplateRes.statusCode(), createTemplateRes.body());
		JsonNode template = json(createTemplateRes);
		String templateId = template.get("id").stringValue();
		assertEquals(templateKey, template.get("key").stringValue());
		assertTrue(createTemplateRes.headers().firstValue("Location").orElse("").endsWith("/api/v1/templates/" + templateId));

		// Duplicate template key -> 409 ProblemDetail
		var dupTemplateRes = send("POST", "/api/v1/templates",
				"{\"key\":\"" + templateKey + "\",\"name\":\"Duplicate\"}");
		assertEquals(409, dupTemplateRes.statusCode(), dupTemplateRes.body());
		assertEquals(409, json(dupTemplateRes).get("status").asInt());

		// Invalid template key -> 400 ProblemDetail with field errors
		var invalidTemplateRes = send("POST", "/api/v1/templates",
				"{\"key\":\"Invalid-Key\",\"name\":\"Bad\"}");
		assertEquals(400, invalidTemplateRes.statusCode(), invalidTemplateRes.body());
		assertNotNull(json(invalidTemplateRes).get("errors").get("key"));

		// Rename template
		var patchTemplateRes = send("PATCH", "/api/v1/templates/" + templateId,
				"{\"name\":\"Pick and Place VR\"}");
		assertEquals(200, patchTemplateRes.statusCode(), patchTemplateRes.body());
		assertEquals("Pick and Place VR", json(patchTemplateRes).get("name").stringValue());

		// List and get template
		var listTemplatesRes = send("GET", "/api/v1/templates", null);
		assertEquals(200, listTemplatesRes.statusCode(), listTemplatesRes.body());
		var getTemplateRes = send("GET", "/api/v1/templates/" + templateId, null);
		assertEquals(200, getTemplateRes.statusCode(), getTemplateRes.body());
		assertEquals("Pick and Place VR", json(getTemplateRes).get("name").stringValue());

		// 2. Create variables
		var createTimeLimitRes = send("POST", "/api/v1/templates/" + templateId + "/variables", """
				{
				  "key": "time_limit",
				  "kind": "parameter",
				  "dataType": "int",
				  "unit": "s",
				  "label": "Time limit",
				  "description": "Max duration per trial"
				}
				""");
		assertEquals(201, createTimeLimitRes.statusCode(), createTimeLimitRes.body());
		String timeLimitId = json(createTimeLimitRes).get("id").stringValue();

		var createShapeRes = send("POST", "/api/v1/templates/" + templateId + "/variables", """
				{
				  "key": "target_shape",
				  "kind": "parameter",
				  "dataType": "enum",
				  "label": "Target shape"
				}
				""");
		assertEquals(201, createShapeRes.statusCode(), createShapeRes.body());
		String shapeId = json(createShapeRes).get("id").stringValue();

		var createCorrectRes = send("POST", "/api/v1/templates/" + templateId + "/variables", """
				{
				  "key": "correct",
				  "kind": "result",
				  "dataType": "bool",
				  "label": "Correct"
				}
				""");
		assertEquals(201, createCorrectRes.statusCode(), createCorrectRes.body());
		String correctId = json(createCorrectRes).get("id").stringValue();

		// Filter variables by kind query param (lowercase ApiEnum)
		var paramVarsRes = send("GET", "/api/v1/templates/" + templateId + "/variables?kind=parameter", null);
		assertEquals(200, paramVarsRes.statusCode(), paramVarsRes.body());
		assertEquals(2, json(paramVarsRes).size());

		// Cosmetic variable update
		var patchVarRes = send("PATCH", "/api/v1/variables/" + timeLimitId,
				"{\"label\":\"Trial time limit\"}");
		assertEquals(200, patchVarRes.statusCode(), patchVarRes.body());
		assertEquals("Trial time limit", json(patchVarRes).get("label").stringValue());

		// Duplicate variable (template, key, kind) -> 409
		var dupVarRes = send("POST", "/api/v1/templates/" + templateId + "/variables",
				"{\"key\":\"time_limit\",\"kind\":\"parameter\",\"dataType\":\"int\"}");
		assertEquals(409, dupVarRes.statusCode(), dupVarRes.body());

		// 3. Create draft schema v1
		var createSchemaV1Res = send("POST", "/api/v1/templates/" + templateId + "/schemas",
				"{\"expectedLevels\":[\"session\",\"block\",\"trial\"]}");
		assertEquals(201, createSchemaV1Res.statusCode(), createSchemaV1Res.body());
		JsonNode schemaV1 = json(createSchemaV1Res);
		String schemaV1Id = schemaV1.get("id").stringValue();
		assertEquals(1, schemaV1.get("version").asInt());
		assertEquals("draft", schemaV1.get("status").stringValue());
		assertTrue(schemaV1.get("hash").isNull());

		// Invalid default value against constraints -> 400
		var badVarBinding = send("PUT", "/api/v1/schemas/" + schemaV1Id + "/variables/" + timeLimitId, """
				{
				  "owner": "server",
				  "required": true,
				  "defaultValue": 99,
				  "constraints": {"min": 0, "max": 30}
				}
				""");
		assertEquals(400, badVarBinding.statusCode(), badVarBinding.body());

		// Valid variable bindings
		var bindTimeLimit = send("PUT", "/api/v1/schemas/" + schemaV1Id + "/variables/" + timeLimitId, """
				{
				  "owner": "server",
				  "required": true,
				  "defaultValue": 15,
				  "constraints": {"min": 0, "max": 30}
				}
				""");
		assertEquals(200, bindTimeLimit.statusCode(), bindTimeLimit.body());

		var bindShape = send("PUT", "/api/v1/schemas/" + schemaV1Id + "/variables/" + shapeId, """
				{
				  "owner": "server",
				  "required": true,
				  "defaultValue": "cube",
				  "constraints": {"values": ["cube", "sphere"]}
				}
				""");
		assertEquals(200, bindShape.statusCode(), bindShape.body());

		var bindCorrect = send("PUT", "/api/v1/schemas/" + schemaV1Id + "/variables/" + correctId, """
				{
				  "owner": "runtime",
				  "required": true
				}
				""");
		assertEquals(200, bindCorrect.statusCode(), bindCorrect.body());

		// Update draft schema expectedLevels and list schemas
		var patchDraftSchema = send("PATCH", "/api/v1/schemas/" + schemaV1Id,
				"{\"expectedLevels\":[\"session\",\"phase\",\"trial\"]}");
		assertEquals(200, patchDraftSchema.statusCode(), patchDraftSchema.body());
		assertEquals("phase", json(patchDraftSchema).get("expectedLevels").get(1).stringValue());
		var listSchemasRes = send("GET", "/api/v1/templates/" + templateId + "/schemas", null);
		assertEquals(200, listSchemasRes.statusCode(), listSchemasRes.body());
		assertEquals(1, json(listSchemasRes).size());

		// Build targeting draft schema -> 409
		var draftBuildRes = send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV1Id + "\",\"version\":\"1.0.0\",\"platform\":\"android-quest\"}");
		assertEquals(409, draftBuildRes.statusCode(), draftBuildRes.body());

		// 4. Publish schema v1
		var publishRes = send("POST", "/api/v1/schemas/" + schemaV1Id + "/publish", null);
		assertEquals(200, publishRes.statusCode(), publishRes.body());
		JsonNode publishedV1 = json(publishRes);
		assertEquals("published", publishedV1.get("status").stringValue());
		String v1Hash = publishedV1.get("hash").stringValue();
		assertTrue(v1Hash.matches("^[0-9a-f]{64}$"), v1Hash);
		assertFalseNull(publishedV1.get("publishedAt"));
		assertEquals(3, publishedV1.get("variables").size());

		// Immutability checks on published schema -> 409
		assertEquals(409, send("PATCH", "/api/v1/schemas/" + schemaV1Id,
				"{\"expectedLevels\":[\"session\",\"trial\"]}").statusCode());
		assertEquals(409, send("PUT", "/api/v1/schemas/" + schemaV1Id + "/variables/" + timeLimitId,
				"{\"owner\":\"build\",\"required\":false}").statusCode());
		assertEquals(409, send("DELETE", "/api/v1/schemas/" + schemaV1Id + "/variables/" + correctId, null).statusCode());
		assertEquals(409, send("POST", "/api/v1/schemas/" + schemaV1Id + "/publish", null).statusCode());

		// Create schema v2 cloned from v1
		var createSchemaV2Res = send("POST", "/api/v1/templates/" + templateId + "/schemas",
				"{\"basedOnSchemaVersionId\":\"" + schemaV1Id + "\"}");
		assertEquals(201, createSchemaV2Res.statusCode(), createSchemaV2Res.body());
		JsonNode schemaV2 = json(createSchemaV2Res);
		assertEquals(2, schemaV2.get("version").asInt());
		assertEquals("draft", schemaV2.get("status").stringValue());
		assertEquals(3, schemaV2.get("variables").size());
		assertEquals(3, schemaV2.get("expectedLevels").size());

		// Remove a variable from draft v2
		assertEquals(204, send("DELETE",
				"/api/v1/schemas/" + schemaV2.get("id").stringValue() + "/variables/" + correctId, null).statusCode());
		var getSchemaV2Res = send("GET", "/api/v1/schemas/" + schemaV2.get("id").stringValue(), null);
		assertEquals(200, getSchemaV2Res.statusCode(), getSchemaV2Res.body());
		assertEquals(2, json(getSchemaV2Res).get("variables").size());

		// 5. Register build with hash verification
		var mismatchHashBuildRes = send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV1Id + "\",\"version\":\"1.0.0\",\"platform\":\"android-quest\",\"schemaHash\":\"deadbeef\"}");
		assertEquals(409, mismatchHashBuildRes.statusCode(), mismatchHashBuildRes.body());

		var createBuildRes = send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV1Id + "\",\"version\":\"1.0.0\",\"platform\":\"android-quest\",\"schemaHash\":\"" + v1Hash + "\"}");
		assertEquals(201, createBuildRes.statusCode(), createBuildRes.body());
		String buildId = json(createBuildRes).get("id").stringValue();

		// Duplicate build (template, version, platform) -> 409
		var dupBuildRes = send("POST", "/api/v1/templates/" + templateId + "/builds",
				"{\"schemaVersionId\":\"" + schemaV1Id + "\",\"version\":\"1.0.0\",\"platform\":\"android-quest\"}");
		assertEquals(409, dupBuildRes.statusCode(), dupBuildRes.body());

		// List builds filtered by schemaVersionId
		var listBuildsRes = send("GET",
				"/api/v1/templates/" + templateId + "/builds?schemaVersionId=" + schemaV1Id, null);
		assertEquals(200, listBuildsRes.statusCode(), listBuildsRes.body());
		assertEquals(1, json(listBuildsRes).size());

		// Get build by ID, delete build
		var getBuildRes = send("GET", "/api/v1/builds/" + buildId, null);
		assertEquals(200, getBuildRes.statusCode(), getBuildRes.body());
		assertEquals("1.0.0", json(getBuildRes).get("version").stringValue());
		assertEquals(204, send("DELETE", "/api/v1/builds/" + buildId, null).statusCode());
		assertEquals(404, send("GET", "/api/v1/builds/" + buildId, null).statusCode());

		// Deleting a template whose variables are referenced by schemas is blocked (409)
		assertEquals(409, send("DELETE", "/api/v1/templates/" + templateId, null).statusCode());

		// Deleting an unused template succeeds (204)
		var tempRes = send("POST", "/api/v1/templates",
				"{\"key\":\"temp_delete_" + suffix + "\",\"name\":\"Disposable\"}");
		assertEquals(201, tempRes.statusCode(), tempRes.body());
		String tempId = json(tempRes).get("id").stringValue();
		assertEquals(204, send("DELETE", "/api/v1/templates/" + tempId, null).statusCode());
		assertEquals(404, send("GET", "/api/v1/templates/" + tempId, null).statusCode());
	}

	@Test
	void exposesOpenApiSpecAndSwaggerUi() throws Exception {
		var docsRes = send("GET", "/v3/api-docs", null);
		assertEquals(200, docsRes.statusCode(), docsRes.body());
		JsonNode paths = json(docsRes).get("paths");
		assertNotNull(paths.get("/api/v1/templates"));
		assertNotNull(paths.get("/api/v1/templates/{templateId}/variables"));
		assertNotNull(paths.get("/api/v1/schemas/{id}/publish"));
		assertNotNull(paths.get("/api/v1/templates/{templateId}/builds"));

		var uiRes = send("GET", "/swagger-ui/index.html", null);
		assertEquals(200, uiRes.statusCode());
	}

	private HttpResponse<String> send(String method, String path, String body) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
				.header("Accept", "application/json");
		if (body != null) {
			builder.header("Content-Type", "application/json")
					.method(method, HttpRequest.BodyPublishers.ofString(body));
		} else {
			builder.method(method, HttpRequest.BodyPublishers.noBody());
		}
		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private JsonNode json(HttpResponse<String> response) throws Exception {
		return objectMapper.readTree(response.body());
	}

	private static void assertFalseNull(JsonNode node) {
		assertNotNull(node);
		assertTrue(!node.isNull());
	}

}
