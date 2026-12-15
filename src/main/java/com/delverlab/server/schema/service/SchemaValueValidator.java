package com.delverlab.server.schema.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import com.delverlab.server.schema.exception.SchemaValidationException;
import com.delverlab.server.variable.model.DataType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class SchemaValueValidator {

	private static final Set<String> NUMERIC_CONSTRAINT_KEYS = Set.of("min", "max");
	private static final Set<String> TEXT_CONSTRAINT_KEYS = Set.of("minLength", "maxLength", "pattern");
	private static final Set<String> ENUM_CONSTRAINT_KEYS = Set.of("values");
	private static final Set<String> VECTOR3_KEYS = Set.of("x", "y", "z");

	public void validateConstraints(DataType dataType, JsonNode constraints) {
		if (constraints == null || constraints.isNull()) {
			if (dataType == DataType.ENUM) {
				throw new SchemaValidationException("Enum variables require constraints with a non-empty 'values' array");
			}
			return;
		}
		if (!constraints.isObject()) {
			throw new SchemaValidationException("Constraints must be a JSON object");
		}
		switch (dataType) {
			case INT -> validateNumericConstraints(constraints, true);
			case FLOAT -> validateNumericConstraints(constraints, false);
			case ENUM -> validateEnumConstraints(constraints);
			case TEXT -> validateTextConstraints(constraints);
			case BOOL, VECTOR3, JSON -> {
				if (!constraints.propertyNames().isEmpty()) {
					throw new SchemaValidationException(
							"Constraints are not supported for data type '" + dataType.value() + "'");
				}
			}
		}
	}

	public void validateValue(DataType dataType, JsonNode value, JsonNode constraints) {
		if (value == null || value.isNull()) {
			return;
		}
		switch (dataType) {
			case INT -> validateIntValue(value, constraints);
			case FLOAT -> validateFloatValue(value, constraints);
			case BOOL -> {
				if (!value.isBoolean()) {
					throw new SchemaValidationException("Value for 'bool' must be a JSON boolean");
				}
			}
			case TEXT -> validateTextValue(value, constraints);
			case ENUM -> validateEnumValue(value, constraints);
			case VECTOR3 -> validateVector3Value(value);
			case JSON -> {
				// Any non-null JSON value is valid for 'json'.
			}
		}
	}

	private void validateNumericConstraints(JsonNode constraints, boolean integerOnly) {
		checkAllowedKeys(constraints, NUMERIC_CONSTRAINT_KEYS, integerOnly ? "int" : "float");
		JsonNode minNode = constraints.get("min");
		JsonNode maxNode = constraints.get("max");
		BigDecimal min = null;
		BigDecimal max = null;
		if (minNode != null && !minNode.isNull()) {
			min = requireNumber(minNode, integerOnly, "Constraint 'min'");
		}
		if (maxNode != null && !maxNode.isNull()) {
			max = requireNumber(maxNode, integerOnly, "Constraint 'max'");
		}
		if (min != null && max != null && min.compareTo(max) > 0) {
			throw new SchemaValidationException("Constraint 'min' must be less than or equal to 'max'");
		}
	}

	private void validateEnumConstraints(JsonNode constraints) {
		checkAllowedKeys(constraints, ENUM_CONSTRAINT_KEYS, "enum");
		JsonNode valuesNode = constraints.get("values");
		if (valuesNode == null || !valuesNode.isArray() || valuesNode.isEmpty()) {
			throw new SchemaValidationException("Enum constraints must contain a non-empty 'values' string array");
		}
		Set<String> seen = new HashSet<>();
		for (JsonNode item : valuesNode) {
			if (!item.isString() || item.stringValue().isBlank()) {
				throw new SchemaValidationException("All enum 'values' entries must be non-blank strings");
			}
			if (!seen.add(item.stringValue())) {
				throw new SchemaValidationException("Duplicate enum value: '" + item.stringValue() + "'");
			}
		}
	}

	private void validateTextConstraints(JsonNode constraints) {
		checkAllowedKeys(constraints, TEXT_CONSTRAINT_KEYS, "text");
		Integer minLength = null;
		Integer maxLength = null;
		JsonNode minNode = constraints.get("minLength");
		JsonNode maxNode = constraints.get("maxLength");
		JsonNode patternNode = constraints.get("pattern");
		if (minNode != null && !minNode.isNull()) {
			if (!minNode.isIntegralNumber() || minNode.asInt() < 0) {
				throw new SchemaValidationException("Constraint 'minLength' must be a non-negative integer");
			}
			minLength = minNode.asInt();
		}
		if (maxNode != null && !maxNode.isNull()) {
			if (!maxNode.isIntegralNumber() || maxNode.asInt() < 0) {
				throw new SchemaValidationException("Constraint 'maxLength' must be a non-negative integer");
			}
			maxLength = maxNode.asInt();
		}
		if (minLength != null && maxLength != null && minLength > maxLength) {
			throw new SchemaValidationException("Constraint 'minLength' must be less than or equal to 'maxLength'");
		}
		if (patternNode != null && !patternNode.isNull()) {
			if (!patternNode.isString()) {
				throw new SchemaValidationException("Constraint 'pattern' must be a regex string");
			}
			try {
				Pattern.compile(patternNode.stringValue());
			} catch (PatternSyntaxException ex) {
				throw new SchemaValidationException("Constraint 'pattern' is not a valid regex: " + ex.getDescription());
			}
		}
	}

	private void validateIntValue(JsonNode value, JsonNode constraints) {
		if (!value.isIntegralNumber()) {
			throw new SchemaValidationException("Default value for 'int' must be a JSON integer");
		}
		BigInteger actual = value.bigIntegerValue();
		if (constraints != null && constraints.isObject()) {
			JsonNode min = constraints.get("min");
			if (min != null && min.isIntegralNumber() && actual.compareTo(min.bigIntegerValue()) < 0) {
				throw new SchemaValidationException("Default value must be >= " + min.bigIntegerValue());
			}
			JsonNode max = constraints.get("max");
			if (max != null && max.isIntegralNumber() && actual.compareTo(max.bigIntegerValue()) > 0) {
				throw new SchemaValidationException("Default value must be <= " + max.bigIntegerValue());
			}
		}
	}

	private void validateFloatValue(JsonNode value, JsonNode constraints) {
		if (!value.isNumber()) {
			throw new SchemaValidationException("Default value for 'float' must be a JSON number");
		}
		BigDecimal actual = value.decimalValue();
		if (constraints != null && constraints.isObject()) {
			JsonNode min = constraints.get("min");
			if (min != null && min.isNumber() && actual.compareTo(min.decimalValue()) < 0) {
				throw new SchemaValidationException("Default value must be >= " + min.decimalValue());
			}
			JsonNode max = constraints.get("max");
			if (max != null && max.isNumber() && actual.compareTo(max.decimalValue()) > 0) {
				throw new SchemaValidationException("Default value must be <= " + max.decimalValue());
			}
		}
	}

	private void validateTextValue(JsonNode value, JsonNode constraints) {
		if (!value.isString()) {
			throw new SchemaValidationException("Default value for 'text' must be a JSON string");
		}
		String text = value.stringValue();
		if (constraints != null && constraints.isObject()) {
			JsonNode minLength = constraints.get("minLength");
			if (minLength != null && minLength.isIntegralNumber() && text.length() < minLength.asInt()) {
				throw new SchemaValidationException("Default value length must be >= " + minLength.asInt());
			}
			JsonNode maxLength = constraints.get("maxLength");
			if (maxLength != null && maxLength.isIntegralNumber() && text.length() > maxLength.asInt()) {
				throw new SchemaValidationException("Default value length must be <= " + maxLength.asInt());
			}
			JsonNode pattern = constraints.get("pattern");
			if (pattern != null && pattern.isString() && !Pattern.matches(pattern.stringValue(), text)) {
				throw new SchemaValidationException("Default value does not match constraint pattern");
			}
		}
	}

	private void validateEnumValue(JsonNode value, JsonNode constraints) {
		if (!value.isString()) {
			throw new SchemaValidationException("Default value for 'enum' must be a JSON string");
		}
		String text = value.stringValue();
		JsonNode allowed = constraints == null ? null : constraints.get("values");
		if (allowed == null || !allowed.isArray()) {
			throw new SchemaValidationException("Enum constraints must define 'values'");
		}
		for (JsonNode option : allowed) {
			if (option.isString() && option.stringValue().equals(text)) {
				return;
			}
		}
		throw new SchemaValidationException("Default value '" + text + "' is not in enum values");
	}

	private void validateVector3Value(JsonNode value) {
		if (!value.isObject()) {
			throw new SchemaValidationException("Default value for 'vector3' must be an object with numeric x, y, z");
		}
		Set<String> keys = new HashSet<>(value.propertyNames());
		if (!keys.equals(VECTOR3_KEYS)) {
			throw new SchemaValidationException("Default value for 'vector3' must have exactly keys x, y, z");
		}
		for (String axis : VECTOR3_KEYS) {
			if (!value.get(axis).isNumber()) {
				throw new SchemaValidationException("Vector3 field '" + axis + "' must be a JSON number");
			}
		}
	}

	private BigDecimal requireNumber(JsonNode node, boolean integerOnly, String label) {
		if (integerOnly) {
			if (!node.isIntegralNumber()) {
				throw new SchemaValidationException(label + " must be an integer");
			}
			return new BigDecimal(node.bigIntegerValue());
		}
		if (!node.isNumber()) {
			throw new SchemaValidationException(label + " must be a number");
		}
		return node.decimalValue();
	}

	private void checkAllowedKeys(JsonNode object, Set<String> allowed, String typeName) {
		for (String key : object.propertyNames()) {
			if (!allowed.contains(key)) {
				throw new SchemaValidationException(
						"Unsupported constraint '" + key + "' for data type '" + typeName + "'");
			}
		}
	}

}
