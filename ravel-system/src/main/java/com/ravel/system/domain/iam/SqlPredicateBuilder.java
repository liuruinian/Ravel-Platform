package com.ravel.system.domain.iam;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adds an unavoidable tenant predicate and validates administrator supplied
 * SQL fragments against an explicit column and parameter allowlist.
 */
public final class SqlPredicateBuilder {
    private static final Pattern IDENTIFIER = Pattern.compile("\\b[A-Za-z_][A-Za-z0-9_.]*\\b");
    private static final Pattern PARAMETER = Pattern.compile(":([A-Za-z_][A-Za-z0-9_]*)");
    private static final Set<String> SQL_WORDS = Set.of("and", "or", "not", "in", "is", "null", "true", "false",
            "like", "between", "ilike", "as");

    private SqlPredicateBuilder() {
    }

    public static SqlPredicate build(String tableAlias, String tenantId, RowPermissionPolicy policy,
                                     Set<String> allowedColumns, Map<String, ?> parameters) {
        Objects.requireNonNull(tableAlias, "tableAlias");
        if (!tableAlias.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("Table alias is not safe");
        }
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(allowedColumns, "allowedColumns");
        Map<String, Object> context = new LinkedHashMap<>();
        if (parameters != null) context.putAll(parameters);
        context.put("tenantId", tenantId);
        SqlPredicate compiled;
        if (policy == null) {
            compiled = new SqlPredicate("1 = 1", Map.of());
        } else if (policy.mode() == RowPermissionPolicy.Mode.DSL) {
            compiled = new RowPermissionDslCompiler(allowedColumns).compile(policy.expression(), context);
        } else {
            validateSql(policy.expression(), allowedColumns, context.keySet());
            compiled = new SqlPredicate(policy.expression(), extractParameters(policy.expression(), context));
        }
        Map<String, Object> result = new LinkedHashMap<>(compiled.parameters());
        result.put("tenantId", tenantId);
        String tenantPredicate = tableAlias + ".tenant_id = :tenantId";
        return new SqlPredicate("(" + tenantPredicate + ") AND (" + compiled.sql() + ")", result);
    }

    private static void validateSql(String sql, Set<String> allowedColumns, Set<String> parameterNames) {
        String stripped = stripStrings(sql).toLowerCase();
        if (stripped.contains(";") || stripped.contains("--") || stripped.contains("/*")
                || stripped.matches(".*\\b(select|union|from|join|insert|update|delete|drop|alter|truncate|create|grant|revoke|copy|execute|call)\\b.*")) {
            throw new IllegalArgumentException("SQL row policy must be a read-only predicate");
        }
        Set<String> allowlist = new LinkedHashSet<>();
        allowedColumns.forEach(value -> allowlist.add(value.toLowerCase()));
        Matcher matcher = IDENTIFIER.matcher(stripped);
        while (matcher.find()) {
            String identifier = matcher.group();
            if (SQL_WORDS.contains(identifier) || identifier.matches("[a-z_][a-z0-9_]*") && parameterNames.contains(identifier)) {
                continue;
            }
            if (!allowlist.contains(identifier)) {
                throw new IllegalArgumentException("SQL row policy identifier is not allowlisted: " + identifier);
            }
        }
        Matcher params = PARAMETER.matcher(sql);
        while (params.find()) {
            if (!parameterNames.contains(params.group(1))) {
                throw new IllegalArgumentException("Missing SQL row policy parameter: " + params.group(1));
            }
        }
    }

    private static Map<String, Object> extractParameters(String sql, Map<String, Object> context) {
        Map<String, Object> values = new LinkedHashMap<>();
        Matcher matcher = PARAMETER.matcher(sql);
        while (matcher.find()) {
            String name = matcher.group(1);
            if (!context.containsKey(name)) {
                throw new IllegalArgumentException("Missing SQL row policy parameter: " + name);
            }
            values.put(name, context.get(name));
        }
        return values;
    }

    private static String stripStrings(String value) {
        return value.replaceAll("'(?:''|[^'])*'", " ");
    }
}
