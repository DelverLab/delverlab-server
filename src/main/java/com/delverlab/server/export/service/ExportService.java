package com.delverlab.server.export.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.delverlab.server.experiment.service.ExperimentService;
import com.delverlab.server.file.dto.FileResponse;
import com.delverlab.server.file.model.FileStatus;
import com.delverlab.server.file.service.FileService;
import com.delverlab.server.session.dto.LeafRowResponse;
import com.delverlab.server.session.dto.RecordedValueResponse;
import com.delverlab.server.session.dto.SessionEventResponse;
import com.delverlab.server.session.dto.SessionNodeResponse;
import com.delverlab.server.session.dto.SessionResponse;
import com.delverlab.server.session.service.SessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class ExportService {

	private final SessionService sessionService;
	private final FileService fileService;
	private final ExperimentService experimentService;
	private final ObjectMapper objectMapper;

	@Transactional(readOnly = true)
	public List<LeafRowResponse> getLeafRows(UUID experimentId, UUID designVersionId, UUID sessionId) {
		if (experimentId != null) {
			experimentService.requireExists(experimentId);
		}
		if (sessionId != null) {
			sessionService.requireExists(sessionId);
		}
		return sessionService.getLeafRows(experimentId, designVersionId, sessionId);
	}

	@Transactional(readOnly = true)
	public String exportLeavesCsv(UUID experimentId, UUID designVersionId, UUID sessionId) {
		List<LeafRowResponse> rows = getLeafRows(experimentId, designVersionId, sessionId);
		return renderLeavesCsv(rows);
	}

	@Transactional(readOnly = true)
	public void writeSessionZip(UUID sessionId, OutputStream out) throws IOException {
		SessionResponse session = sessionService.getById(sessionId);
		List<SessionNodeResponse> nodes = sessionService.listNodes(sessionId);
		List<RecordedValueResponse> values = sessionService.listValues(sessionId);
		List<SessionEventResponse> events = sessionService.listEvents(sessionId);
		List<LeafRowResponse> leafRows = sessionService.getLeafRows(null, null, sessionId);
		List<FileResponse> files = fileService.listBySession(sessionId);

		try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
			writeTextEntry(zip, "session.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(session));
			writeTextEntry(zip, "nodes.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(nodes));
			writeTextEntry(zip, "values.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(values));
			writeTextEntry(zip, "events.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(events));
			writeTextEntry(zip, "leaves.csv", renderLeavesCsv(leafRows));
			writeTextEntry(zip, "files.json", objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(files));

			for (FileResponse file : files) {
				if (file.status() == FileStatus.COMPLETE) {
					FileService.FileDownload download = fileService.openContent(file.id());
					zip.putNextEntry(new ZipEntry("blobs/" + file.storageKey()));
					try (InputStream stream = download.stream()) {
						stream.transferTo(zip);
					}
					zip.closeEntry();
				}
			}
		}
	}

	public String renderLeavesCsv(List<LeafRowResponse> rows) {
		Set<String> paramKeys = new TreeSet<>();
		Set<String> resultKeys = new TreeSet<>();
		for (LeafRowResponse row : rows) {
			if (row.params() != null && row.params().isObject()) {
				paramKeys.addAll(row.params().propertyNames());
			}
			if (row.results() != null && row.results().isObject()) {
				resultKeys.addAll(row.results().propertyNames());
			}
		}

		StringBuilder sb = new StringBuilder();
		List<String> headers = new ArrayList<>();
		headers.add("session_id");
		headers.add("participant");
		headers.add("condition");
		headers.add("parent_name");
		headers.add("leaf_num");
		headers.add("plan_source");
		for (String key : paramKeys) {
			headers.add("param." + key);
		}
		for (String key : resultKeys) {
			headers.add("result." + key);
		}
		appendCsvLine(sb, headers);

		for (LeafRowResponse row : rows) {
			List<String> cells = new ArrayList<>(headers.size());
			cells.add(row.sessionId().toString());
			cells.add(row.participant() != null ? row.participant() : "");
			cells.add(row.condition() != null ? row.condition() : "");
			cells.add(row.parentName() != null ? row.parentName() : "");
			cells.add(Integer.toString(row.leafNum()));
			cells.add(row.planSource().value());
			for (String key : paramKeys) {
				cells.add(formatJsonCell(row.params() != null ? row.params().get(key) : null));
			}
			for (String key : resultKeys) {
				cells.add(formatJsonCell(row.results() != null ? row.results().get(key) : null));
			}
			appendCsvLine(sb, cells);
		}
		return sb.toString();
	}

	private String formatJsonCell(JsonNode node) {
		if (node == null || node.isNull()) {
			return "";
		}
		if (node.isString()) {
			return node.stringValue();
		}
		if (node.isValueNode()) {
			return node.asString();
		}
		return objectMapper.writeValueAsString(node);
	}

	private static void appendCsvLine(StringBuilder sb, List<String> cells) {
		for (int i = 0; i < cells.size(); i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append(escapeCsv(cells.get(i)));
		}
		sb.append("\r\n");
	}

	private static String escapeCsv(String value) {
		if (value == null) {
			return "";
		}
		if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
				|| value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
			return '"' + value.replace("\"", "\"\"") + '"';
		}
		return value;
	}

	private static void writeTextEntry(ZipOutputStream zip, String name, String content) throws IOException {
		zip.putNextEntry(new ZipEntry(name));
		zip.write(content.getBytes(StandardCharsets.UTF_8));
		zip.closeEntry();
	}

}
