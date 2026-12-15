package com.delverlab.server.design.repository;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
public class DesignJdbcRepository {

	private static final String EFFECTIVE_VALUES_WITH_CONDITION_SQL = """
			with recursive ancestors as (
			  select id, parent_id, 0 as depth from design_nodes where id = ?
			  union all
			  select n.id, n.parent_id, a.depth + 1
			  from design_nodes n join ancestors a on n.id = a.parent_id
			)
			select distinct on (dv.variable_id) dv.variable_id, v.key, dv.value::text as value_json
			from ancestors a
			join design_values dv on dv.node_id = a.id
			                     and (dv.condition_id is null or dv.condition_id = ?)
			join variables v on v.id = dv.variable_id
			order by dv.variable_id, a.depth, (dv.condition_id is not null) desc
			""";

	private static final String EFFECTIVE_VALUES_GENERAL_SQL = """
			with recursive ancestors as (
			  select id, parent_id, 0 as depth from design_nodes where id = ?
			  union all
			  select n.id, n.parent_id, a.depth + 1
			  from design_nodes n join ancestors a on n.id = a.parent_id
			)
			select distinct on (dv.variable_id) dv.variable_id, v.key, dv.value::text as value_json
			from ancestors a
			join design_values dv on dv.node_id = a.id and dv.condition_id is null
			join variables v on v.id = dv.variable_id
			order by dv.variable_id, a.depth
			""";

	private final JdbcTemplate jdbcTemplate;
	private final ObjectMapper objectMapper;

	public List<CascadedValueRow> findEffectiveDesignValues(UUID nodeId, UUID conditionId) {
		if (conditionId == null) {
			return jdbcTemplate.query(EFFECTIVE_VALUES_GENERAL_SQL, (rs, rowNum) -> new CascadedValueRow(
					UUID.fromString(rs.getString("variable_id")),
					rs.getString("key"),
					parseJson(rs.getString("value_json"))
			), nodeId);
		}
		return jdbcTemplate.query(EFFECTIVE_VALUES_WITH_CONDITION_SQL, (rs, rowNum) -> new CascadedValueRow(
				UUID.fromString(rs.getString("variable_id")),
				rs.getString("key"),
				parseJson(rs.getString("value_json"))
		), nodeId, conditionId);
	}

	private JsonNode parseJson(String json) {
		return objectMapper.readTree(json);
	}

	public record CascadedValueRow(UUID variableId, String key, JsonNode value) {
	}

}
