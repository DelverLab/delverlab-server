package com.delverlab.server;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("dev")
class DesignAndExecutionTriggersIntegrationTest {

	@Autowired
	JdbcTemplate jdbcTemplate;

	@Test
	void enforcesDesignLockAndRecordedValueImmutabilityTriggersAtDatabaseLevel() {
		String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
		UUID templateId = jdbcTemplate.queryForObject(
				"insert into templates (key, name) values (?, 'Trigger Test') returning id",
				UUID.class, "trig_des_" + suffix);
		UUID variableId = jdbcTemplate.queryForObject(
				"insert into variables (template_id, key, kind, data_type) values (?, 'speed', 'parameter', 'int') returning id",
				UUID.class, templateId);
		UUID schemaId = jdbcTemplate.queryForObject(
				"insert into schema_versions (template_id, version, status) values (?, 1, 'draft') returning id",
				UUID.class, templateId);
		jdbcTemplate.update(
				"insert into schema_variables (schema_version_id, variable_id) values (?, ?)",
				schemaId, variableId);
		jdbcTemplate.update(
				"update schema_versions set status = 'published', hash = 'h' where id = ?",
				schemaId);
		UUID buildId = jdbcTemplate.queryForObject(
				"insert into builds (template_id, schema_version_id, version) values (?, ?, '1.0.0') returning id",
				UUID.class, templateId, schemaId);
		UUID expId = jdbcTemplate.queryForObject(
				"insert into experiments (template_id, name) values (?, 'Exp') returning id",
				UUID.class, templateId);
		UUID dvId = jdbcTemplate.queryForObject(
				"insert into design_versions (experiment_id, version, schema_version_id) values (?, 1, ?) returning id",
				UUID.class, expId, schemaId);
		UUID lvlId = jdbcTemplate.queryForObject(
				"insert into design_levels (design_version_id, depth, name) values (?, 0, 'session') returning id",
				UUID.class, dvId);
		UUID condId = jdbcTemplate.queryForObject(
				"insert into conditions (design_version_id, key) values (?, 'A') returning id",
				UUID.class, dvId);
		UUID nodeId = jdbcTemplate.queryForObject(
				"insert into design_nodes (design_version_id, level_id, name) values (?, ?, 'Root') returning id",
				UUID.class, dvId, lvlId);
		UUID valId = jdbcTemplate.queryForObject(
				"insert into design_values (node_id, condition_id, variable_id, value) values (?, ?, ?, '5'::jsonb) returning id",
				UUID.class, nodeId, condId, variableId);
		UUID facId = jdbcTemplate.queryForObject(
				"insert into design_factors (node_id, variable_id, levels) values (?, ?, '[1,2]'::jsonb) returning id",
				UUID.class, nodeId, variableId);

		// Lock design version
		jdbcTemplate.update("update design_versions set locked = true where id = ?", dvId);

		// All mutations on locked design must fail at DB level
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update design_versions set locked = false where id = ?", dvId));
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("insert into design_levels (design_version_id, depth, name) values (?, 1, 'trial')", dvId));
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update conditions set target_count = 10 where id = ?", condId));
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update design_nodes set name = 'Hacked' where id = ?", nodeId));
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update design_values set value = '99'::jsonb where id = ?", valId));
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update design_factors set levels = '[3]'::jsonb where id = ?", facId));

		// Recorded values cannot be updated
		UUID sessionId = UUID.randomUUID();
		UUID sessionNodeId = UUID.randomUUID();
		jdbcTemplate.update("insert into sessions (id, build_id, design_version_id, plan_source) values (?, ?, ?, 'live')",
				sessionId, buildId, dvId);
		jdbcTemplate.update("insert into session_nodes (id, session_id, level_name, position) values (?, ?, 'trial', 0)",
				sessionNodeId, sessionId);
		jdbcTemplate.update("insert into recorded_values (session_node_id, variable_id, value, source) values (?, ?, '5'::jsonb, 'server')",
				sessionNodeId, variableId);
		assertThrows(DataAccessException.class, () ->
				jdbcTemplate.update("update recorded_values set value = '99'::jsonb where session_node_id = ? and variable_id = ?",
						sessionNodeId, variableId));
	}

}
