package com.delverlab.server.plan.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.delverlab.server.design.dto.ConditionResponse;
import com.delverlab.server.design.dto.DesignFactorResponse;
import com.delverlab.server.design.dto.DesignLevelResponse;
import com.delverlab.server.design.dto.DesignNodeResponse;
import com.delverlab.server.design.dto.DesignValueResponse;
import com.delverlab.server.design.dto.DesignVersionResponse;
import com.delverlab.server.design.model.Ordering;
import com.delverlab.server.plan.dto.PlanNodeResponse;
import com.delverlab.server.plan.dto.ResolvedPlanValue;
import com.delverlab.server.plan.dto.SessionPlanResponse;
import com.delverlab.server.plan.exception.PlanValidationException;
import com.delverlab.server.plan.model.DeterministicPrng;
import com.delverlab.server.plan.model.PlanInput;
import com.delverlab.server.schema.dto.SchemaVariableResponse;
import com.delverlab.server.schema.dto.SchemaVersionResponse;
import com.delverlab.server.variable.model.VariableKind;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Pure, deterministic session plan generator.
 *
 * <p>No database access, no I/O, no clock reads. Identical inputs always produce an identical plan.
 */
@Component
public class PlanEngine {

	private static final Comparator<DesignNodeResponse> NODE_ORDER =
			Comparator.comparingInt(DesignNodeResponse::position)
					.thenComparing(n -> n.id().toString());

	public SessionPlanResponse generate(PlanInput input) {
		DesignVersionResponse design = input.design();
		SchemaVersionResponse schema = input.schema();
		if (!design.schemaVersionId().equals(schema.id())) {
			throw new PlanValidationException("Design schemaVersionId does not match provided schema");
		}
		if (input.participantIndex() < 0) {
			throw new PlanValidationException("participantIndex must be non-negative");
		}

		Map<UUID, ConditionResponse> conditionsById = design.conditions().stream()
				.collect(Collectors.toMap(ConditionResponse::id, Function.identity()));
		String conditionKey = null;
		if (input.conditionId() != null) {
			ConditionResponse condition = conditionsById.get(input.conditionId());
			if (condition == null) {
				throw new PlanValidationException("Condition does not belong to this design version");
			}
			conditionKey = condition.key();
		}

		Map<UUID, DesignLevelResponse> levelsById = design.levels().stream()
				.collect(Collectors.toMap(DesignLevelResponse::id, Function.identity()));
		Map<UUID, SchemaVariableResponse> schemaVarsById = schema.variables().stream()
				.collect(Collectors.toMap(SchemaVariableResponse::variableId, Function.identity()));

		Map<UUID, List<DesignNodeResponse>> childrenByParent = new HashMap<>();
		List<DesignNodeResponse> rootTemplates = new ArrayList<>();
		for (DesignNodeResponse node : design.nodes()) {
			if (node.parentId() == null) {
				rootTemplates.add(node);
			} else {
				childrenByParent.computeIfAbsent(node.parentId(), k -> new ArrayList<>()).add(node);
			}
		}
		rootTemplates.sort(NODE_ORDER);
		childrenByParent.values().forEach(list -> list.sort(NODE_ORDER));

		Map<UUID, List<DesignValueResponse>> valuesByNode = design.values().stream()
				.collect(Collectors.groupingBy(DesignValueResponse::nodeId));
		Map<UUID, List<DesignFactorResponse>> factorsByNode = design.factors().stream()
				.collect(Collectors.groupingBy(DesignFactorResponse::nodeId));

		DeterministicPrng prng = new DeterministicPrng(input.seed());
		List<PendingNode> expandedRoots = expandTemplateList(
				rootTemplates,
				Ordering.FIXED,
				Map.of(),
				input.conditionId(),
				input.participantIndex(),
				levelsById,
				schemaVarsById,
				schema.variables(),
				childrenByParent,
				valuesByNode,
				factorsByNode,
				prng
		);

		List<PlanNodeResponse> roots = materialize(expandedRoots);
		int leafCount = countLeaves(roots);

		return new SessionPlanResponse(
				DeterministicPrng.ALGORITHM,
				design.id(),
				schema.id(),
				schema.hash(),
				input.conditionId(),
				conditionKey,
				input.seed(),
				input.participantIndex(),
				leafCount,
				roots
		);
	}

	private List<PendingNode> expandTemplateList(
			List<DesignNodeResponse> templates,
			Ordering ordering,
			Map<String, ResolvedPlanValue> inheritedParams,
			UUID conditionId,
			int participantIndex,
			Map<UUID, DesignLevelResponse> levelsById,
			Map<UUID, SchemaVariableResponse> schemaVarsById,
			List<SchemaVariableResponse> allSchemaVars,
			Map<UUID, List<DesignNodeResponse>> childrenByParent,
			Map<UUID, List<DesignValueResponse>> valuesByNode,
			Map<UUID, List<DesignFactorResponse>> factorsByNode,
			DeterministicPrng prng
	) {
		List<PendingNode> expanded = new ArrayList<>();
		for (DesignNodeResponse template : templates) {
			DesignLevelResponse level = levelsById.get(template.levelId());
			if (level == null) {
				throw new PlanValidationException("Missing level for node " + template.id());
			}

			Map<String, ResolvedPlanValue> baseParams = new TreeMap<>(inheritedParams);
			List<DesignValueResponse> nodeValues = valuesByNode.getOrDefault(template.id(), List.of());
			// General values first, then condition-specific values override
			for (DesignValueResponse dv : nodeValues) {
				if (dv.conditionId() == null) {
					applyDesignValue(baseParams, dv, schemaVarsById);
				}
			}
			if (conditionId != null) {
				for (DesignValueResponse dv : nodeValues) {
					if (conditionId.equals(dv.conditionId())) {
						applyDesignValue(baseParams, dv, schemaVarsById);
					}
				}
			}

			List<DesignFactorResponse> factors = new ArrayList<>(
					factorsByNode.getOrDefault(template.id(), List.of()));
			factors.sort(Comparator.comparing(f -> {
				SchemaVariableResponse var = schemaVarsById.get(f.variableId());
				return var != null ? var.key() : f.variableId().toString();
			}));

			List<Map<String, ResolvedPlanValue>> factorCombinations = expandFactors(factors, schemaVarsById);
			int repetitions = Math.max(1, template.repetitions());
			List<DesignNodeResponse> childTemplates = childrenByParent.getOrDefault(template.id(), List.of());

			for (int rep = 0; rep < repetitions; rep++) {
				for (Map<String, ResolvedPlanValue> combo : factorCombinations) {
					Map<String, ResolvedPlanValue> nodeParams = new TreeMap<>(baseParams);
					nodeParams.putAll(combo);
					if (childTemplates.isEmpty()) {
						// Leaf node: apply schema defaults for unset parameter variables
						for (SchemaVariableResponse sv : allSchemaVars) {
							if (sv.kind() == VariableKind.PARAMETER
									&& sv.defaultValue() != null
									&& !sv.defaultValue().isNull()
									&& !nodeParams.containsKey(sv.key())) {
								nodeParams.put(sv.key(), new ResolvedPlanValue(
										sv.variableId(), sv.defaultValue(), "default"));
							}
						}
					}
					List<PendingNode> children = childTemplates.isEmpty()
							? List.of()
							: expandTemplateList(
									childTemplates,
									template.childOrdering(),
									nodeParams,
									conditionId,
									participantIndex,
									levelsById,
									schemaVarsById,
									allSchemaVars,
									childrenByParent,
									valuesByNode,
									factorsByNode,
									prng
							);
					expanded.add(new PendingNode(
							template.id(),
							level.name(),
							template.name(),
							level.depth(),
							template.control(),
							new LinkedHashMap<>(nodeParams),
							children
					));
				}
			}
		}

		return applyOrdering(expanded, ordering, participantIndex, prng);
	}

	private static void applyDesignValue(
			Map<String, ResolvedPlanValue> params,
			DesignValueResponse dv,
			Map<UUID, SchemaVariableResponse> schemaVarsById
	) {
		SchemaVariableResponse sv = schemaVarsById.get(dv.variableId());
		if (sv != null) {
			params.put(sv.key(), new ResolvedPlanValue(sv.variableId(), dv.value(), "server"));
		}
	}

	private static List<Map<String, ResolvedPlanValue>> expandFactors(
			List<DesignFactorResponse> factors,
			Map<UUID, SchemaVariableResponse> schemaVarsById
	) {
		List<Map<String, ResolvedPlanValue>> combos = new ArrayList<>();
		combos.add(Map.of());
		for (DesignFactorResponse factor : factors) {
			SchemaVariableResponse sv = schemaVarsById.get(factor.variableId());
			if (sv == null || factor.levels() == null || !factor.levels().isArray() || factor.levels().isEmpty()) {
				continue;
			}
			List<Map<String, ResolvedPlanValue>> next = new ArrayList<>();
			for (Map<String, ResolvedPlanValue> existing : combos) {
				for (JsonNode levelValue : factor.levels()) {
					Map<String, ResolvedPlanValue> merged = new LinkedHashMap<>(existing);
					merged.put(sv.key(), new ResolvedPlanValue(sv.variableId(), levelValue, "server"));
					next.add(merged);
				}
			}
			combos = next;
		}
		return combos;
	}

	private static List<PendingNode> applyOrdering(
			List<PendingNode> items,
			Ordering ordering,
			int participantIndex,
			DeterministicPrng prng
	) {
		if (items.size() <= 1 || ordering == null || ordering == Ordering.FIXED) {
			return items;
		}
		List<PendingNode> copy = new ArrayList<>(items);
		return switch (ordering) {
			case FIXED -> copy;
			case RANDOM -> {
				prng.shuffle(copy);
				yield copy;
			}
			case COUNTERBALANCE -> counterbalance(copy, participantIndex);
			case LATIN_SQUARE -> williamsLatinSquare(copy, participantIndex);
		};
	}

	private static <T> List<T> counterbalance(List<T> items, int participantIndex) {
		int n = items.size();
		if (n > 6) {
			return williamsLatinSquare(items, participantIndex);
		}
		int fact = 1;
		for (int i = 2; i <= n; i++) {
			fact *= i;
		}
		int permIndex = Math.floorMod(participantIndex, fact);
		List<T> pool = new ArrayList<>(items);
		List<T> result = new ArrayList<>(n);
		int divisor = fact;
		for (int remaining = n; remaining > 0; remaining--) {
			divisor /= remaining;
			int pick = permIndex / divisor;
			permIndex %= divisor;
			result.add(pool.remove(pick));
		}
		return result;
	}

	private static <T> List<T> williamsLatinSquare(List<T> items, int participantIndex) {
		int n = items.size();
		int cycle = (n % 2 == 0) ? n : 2 * n;
		int row = Math.floorMod(participantIndex, cycle);
		boolean reverse = row >= n;
		int baseRow = row % n;

		List<T> result = new ArrayList<>(n);
		for (int col = 0; col < n; col++) {
			int offset = (col % 2 == 0) ? (col / 2) : (n - ((col + 1) / 2));
			int idx = (baseRow + offset) % n;
			result.add(items.get(idx));
		}
		if (reverse) {
			List<T> reversed = new ArrayList<>(n);
			for (int i = n - 1; i >= 0; i--) {
				reversed.add(result.get(i));
			}
			return reversed;
		}
		return result;
	}

	private static List<PlanNodeResponse> materialize(List<PendingNode> pending) {
		int count = pending.size();
		List<PlanNodeResponse> out = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			PendingNode node = pending.get(i);
			List<PlanNodeResponse> children = materialize(node.children());
			out.add(new PlanNodeResponse(
					node.designNodeId(),
					node.level(),
					node.name(),
					node.depth(),
					i,
					count,
					children.isEmpty(),
					node.control(),
					Map.copyOf(node.params()),
					children
			));
		}
		return out;
	}

	private static int countLeaves(List<PlanNodeResponse> nodes) {
		int count = 0;
		for (PlanNodeResponse node : nodes) {
			if (node.leaf()) {
				count++;
			} else {
				count += countLeaves(node.children());
			}
		}
		return count;
	}

	private record PendingNode(
			UUID designNodeId,
			String level,
			String name,
			int depth,
			com.delverlab.server.design.model.NodeControl control,
			Map<String, ResolvedPlanValue> params,
			List<PendingNode> children
	) {
	}

}
