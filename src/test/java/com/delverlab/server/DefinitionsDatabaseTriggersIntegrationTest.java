package com.delverlab.server;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("dev")
class DefinitionsDatabaseTriggersIntegrationTest {

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void enforcesImmutabilityTriggersAtDatabaseLevel() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		UUID templateId = jdbcTemplate.queryForObject(
				"insert into templates (key, name) values (?, ?) returning id",
				UUID.class, "trigger_test_" + suffix, "Trigger Test");

		try {
			UUID varId = jdbcTemplate.queryForObject(
					"insert into variables (template_id, key, kind, data_type, unit, label) values (?, ?, 'parameter', 'int', 's', 'Label') returning id",
					UUID.class, templateId, "duration");
			UUID var2Id = jdbcTemplate.queryForObject(
					"insert into variables (template_id, key, kind, data_type) values (?, ?, 'result', 'bool') returning id",
					UUID.class, templateId, "passed");

			// Cosmetic edit allowed
			assertDoesNotThrow(() -> jdbcTemplate.update(
					"update variables set label = 'Updated', description = 'Desc' where id = ?", varId));

			// Identity edits blocked by variables_identity_lock
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update variables set key = 'other' where id = ?", varId));
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update variables set kind = 'result' where id = ?", varId));
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update variables set data_type = 'float' where id = ?", varId));
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update variables set unit = 'ms' where id = ?", varId));

			UUID schemaId = jdbcTemplate.queryForObject(
					"insert into schema_versions (template_id, version, status) values (?, 1, 'draft') returning id",
					UUID.class, templateId);

			// Draft edits allowed
			assertDoesNotThrow(() -> jdbcTemplate.update(
					"insert into schema_variables (schema_version_id, variable_id, owner, required) values (?, ?, 'server', true)",
					schemaId, varId));

			// Publish schema
			assertDoesNotThrow(() -> jdbcTemplate.update(
					"update schema_versions set status = 'published', hash = 'abc', published_at = now() where id = ?",
					schemaId));

			// Published schema_versions locked
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update schema_versions set hash = 'xyz' where id = ?", schemaId));

			// Published schema_variables locked for insert, update, delete
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"insert into schema_variables (schema_version_id, variable_id, owner, required) values (?, ?, 'runtime', false)",
					schemaId, var2Id));
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"update schema_variables set required = false where schema_version_id = ? and variable_id = ?",
					schemaId, varId));
			assertThrows(DataAccessException.class, () -> jdbcTemplate.update(
					"delete from schema_variables where schema_version_id = ? and variable_id = ?",
					schemaId, varId));
		} finally {
			// Delete schema_versions first so schema_variables are removed before variables_cascade
			jdbcTemplate.update("delete from schema_versions where template_id = ?", templateId);
			jdbcTemplate.update("delete from templates where id = ?", templateId);
		}
	}

}
