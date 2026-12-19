package com.ravel.system.domain.iam;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record SqlPredicate(String sql, Map<String, Object> parameters) {
    public SqlPredicate {
        Objects.requireNonNull(sql, "sql");
        parameters = Map.copyOf(new LinkedHashMap<>(parameters == null ? Map.of() : parameters));
    }
}
