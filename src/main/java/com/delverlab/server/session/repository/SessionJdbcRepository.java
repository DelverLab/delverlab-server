package com.delverlab.server.session.repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.delverlab.server.session.dto.LeafRowResponse;
import com.delverlab.server.session.dto.RecordedValueResponse;
import com.delverlab.server.session.dto.SessionEventResponse;
import com.delverlab.server.session.dto.SessionNodeResponse;
import com.delverlab.server.session.model.PlanSource;
import com.delverlab.server.session.model.ValueSource;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
public class SessionJdbcRepository {

	private final JdbcTemplate jdbcTemplate;
	private final ObjectMapper objectMapper;

	public Map<UUID, Long> countSessionsByCondition(UUID designVersionId) {
		String sql = """
				select condition_id, count(*) as cnt
				from sessions
				where design_version_id = ? and condition_id is not null
				group by condition_id
				""";
		Map<UUID, Long> counts = new HashMap<>();
		jdbcTemplate.query(sql, rs -> {
			counts.put(UUID.fromString(rs.getString("condition_id")), rs.getLong("cnt"));
		}, designVersionId);
		return counts;
	}

	public List<UUID> findSessionIdsByFilters(
			UUID designVersionId, UUID buildId, UUID participantId, UUID deviceId) {
		StringBuilder sql = new StringBuilder("select id from sessions where 1=1");
		List<Object> args = new ArrayList<>();
		if (designVersionId != null) {
			sql.append(" and design_version_id = ?");
			args.add(designVersionId);
		}
		if (buildId != null) {
			sql.append(" and build_id = ?");
			args.add(buildId);
		}
		if (participantId != null) {
			sql.append(" and participant_id = ?");
			args.add(participantId);
		}
		if (deviceId != null) {
			sql.append(" and device_id = ?");
			args.add(deviceId);
		}
		sql.append(" order by synced_at desc");
		return jdbcTemplate.query(sql.toString(),
				(rs, rowNum) -> UUID.fromString(rs.getString("id")), args.toArray());
	}

	public int insertNodeIgnoreConflict(
			UUID id,
			UUID sessionId,
			UUID parentId,
			UUID designNodeId,
			String levelName,
			String name,
			int position,
			Instant startedAt,
			Instant endedAt
	) {
		String sql = """
				insert into session_nodes (id, session_id, parent_id, design_node_id, level_name, name, position, started_at, ended_at)
				values (?, ?, ?, ?, ?, ?, ?, ?, ?)
				on conflict (id) do nothing
				""";
		return jdbcTemplate.update(sql, id, sessionId, parentId, designNodeId, levelName, name, position,
				toTimestamp(startedAt), toTimestamp(endedAt));
	}

	public Set<UUID> findNodeIdsForSession(UUID sessionId) {
		List<UUID> ids = jdbcTemplate.query(
				"select id from session_nodes where session_id = ?",
				(rs, rowNum) -> UUID.fromString(rs.getString("id")),
				sessionId
		);
		return new HashSet<>(ids);
	}

	public boolean nodeBelongsToSession(UUID sessionId, UUID nodeId) {
		Integer count = jdbcTemplate.queryForObject(
				"select count(*) from session_nodes where id = ? and session_id = ?",
				Integer.class, nodeId, sessionId);
		return count != null && count > 0;
	}

	public List<SessionNodeResponse> findNodesBySessionId(UUID sessionId) {
		String sql = """
				select id, session_id, parent_id, design_node_id, level_name, name, position, started_at, ended_at
				from session_nodes
				where session_id = ?
				order by parent_id nulls first, position asc, id asc
				""";
		return jdbcTemplate.query(sql, (rs, rowNum) -> new SessionNodeResponse(
				UUID.fromString(rs.getString("id")),
				UUID.fromString(rs.getString("session_id")),
				parseUuid(rs.getString("parent_id")),
				parseUuid(rs.getString("design_node_id")),
				rs.getString("level_name"),
				rs.getString("name"),
				rs.getInt("position"),
				toInstant(rs.getTimestamp("started_at")),
				toInstant(rs.getTimestamp("ended_at"))
		), sessionId);
	}

	public int insertRecordedValueIgnoreConflict(
			UUID sessionNodeId,
			UUID variableId,
			JsonNode value,
			ValueSource source,
			JsonNode plannedValue,
			Instant recordedAt
	) {
		String sql = """
				insert into recorded_values (session_node_id, variable_id, value, source, planned_value, recorded_at)
				values (?, ?, ?::jsonb, ?::value_source, ?::jsonb, ?)
				on conflict (session_node_id, variable_id) do nothing
				""";
		return jdbcTemplate.update(sql,
				sessionNodeId,
				variableId,
				toJson(value),
				source.value(),
				plannedValue == null || plannedValue.isNull() ? null : toJson(plannedValue),
				toTimestamp(recordedAt)
		);
	}

	public List<RecordedValueResponse> findRecordedValuesBySessionId(UUID sessionId) {
		String sql = """
				select rv.session_node_id, rv.variable_id, v.key as variable_key,
				       rv.value::text as value_json, rv.source::text as source,
				       rv.planned_value::text as planned_value_json, rv.recorded_at,
				       rv.value_num, rv.value_text
				from recorded_values rv
				join session_nodes sn on sn.id = rv.session_node_id
				join variables v on v.id = rv.variable_id
				where sn.session_id = ?
				order by sn.position asc, sn.id asc, v.key asc
				""";
		return jdbcTemplate.query(sql, (rs, rowNum) -> {
			String plannedJson = rs.getString("planned_value_json");
			BigDecimal valueNum = rs.getBigDecimal("value_num");
			return new RecordedValueResponse(
					UUID.fromString(rs.getString("session_node_id")),
					UUID.fromString(rs.getString("variable_id")),
					rs.getString("variable_key"),
					parseJson(rs.getString("value_json")),
					ValueSource.fromValue(rs.getString("source")),
					plannedJson == null ? null : parseJson(plannedJson),
					toInstant(rs.getTimestamp("recorded_at")),
					valueNum,
					rs.getString("value_text")
			);
		}, sessionId);
	}

	public int insertEventIgnoreConflict(
			UUID id,
			UUID sessionNodeId,
			String kind,
			JsonNode data,
			Instant at
	) {
		String sql = """
				insert into session_events (id, session_node_id, kind, data, at)
				values (?, ?, ?, ?::jsonb, ?)
				on conflict (id) do nothing
				""";
		return jdbcTemplate.update(sql,
				id,
				sessionNodeId,
				kind,
				data == null || data.isNull() ? null : toJson(data),
				toTimestamp(at)
		);
	}

	public List<SessionEventResponse> findEventsBySessionId(UUID sessionId) {
		String sql = """
				select e.id, e.session_node_id, e.kind, e.data::text as data_json, e.at
				from session_events e
				join session_nodes sn on sn.id = e.session_node_id
				where sn.session_id = ?
				order by e.at asc, e.id asc
				""";
		return jdbcTemplate.query(sql, (rs, rowNum) -> {
			String dataJson = rs.getString("data_json");
			return new SessionEventResponse(
					UUID.fromString(rs.getString("id")),
					UUID.fromString(rs.getString("session_node_id")),
					rs.getString("kind"),
					dataJson == null ? null : parseJson(dataJson),
					toInstant(rs.getTimestamp("at"))
			);
		}, sessionId);
	}

	public List<LeafRowResponse> findLeafRows(UUID experimentId, UUID designVersionId, UUID sessionId) {
		StringBuilder sql = new StringBuilder("""
				select lr.session_id, lr.participant, lr.condition, lr.parent_name, lr.leaf_num,
				       lr.plan_source::text as plan_source, lr.params::text as params_json, lr.results::text as results_json
				from leaf_rows lr
				join sessions s on s.id = lr.session_id
				left join design_versions dv on dv.id = s.design_version_id
				where 1=1
				""");
		List<Object> args = new ArrayList<>();
		if (experimentId != null) {
			sql.append(" and dv.experiment_id = ?");
			args.add(experimentId);
		}
		if (designVersionId != null) {
			sql.append(" and s.design_version_id = ?");
			args.add(designVersionId);
		}
		if (sessionId != null) {
			sql.append(" and lr.session_id = ?");
			args.add(sessionId);
		}
		sql.append(" order by lr.session_id asc, lr.parent_name nulls first, lr.leaf_num asc");
		return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> {
			String paramsJson = rs.getString("params_json");
			String resultsJson = rs.getString("results_json");
			return new LeafRowResponse(
					UUID.fromString(rs.getString("session_id")),
					rs.getString("participant"),
					rs.getString("condition"),
					rs.getString("parent_name"),
					rs.getInt("leaf_num"),
					PlanSource.fromValue(rs.getString("plan_source")),
					paramsJson == null ? null : parseJson(paramsJson),
					resultsJson == null ? null : parseJson(resultsJson)
			);
		}, args.toArray());
	}

	private String toJson(JsonNode node) {
		return objectMapper.writeValueAsString(node);
	}

	private JsonNode parseJson(String json) {
		return objectMapper.readTree(json);
	}

	private static UUID parseUuid(String raw) {
		return raw == null ? null : UUID.fromString(raw);
	}

	private static Timestamp toTimestamp(Instant instant) {
		return instant == null ? null : Timestamp.from(instant);
	}

	private static Instant toInstant(Timestamp ts) {
		return ts == null ? null : ts.toInstant();
	}

}
