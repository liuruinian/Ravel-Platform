package com.ravel.system.domain.apiroute;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Compare a complete validated document to the previous catalog. A single registration never withdraws siblings. */
public final class ApiRouteCatalog {
    private ApiRouteCatalog() { }

    public static Plan reconcile(List<ApiRoute> existing, List<OpenApiOperation> operations, String singleCode) {
        var current = existing.stream().collect(Collectors.toMap(r -> r.operation().routeCode(), Function.identity()));
        var actual = new LinkedHashMap<String, OpenApiOperation>();
        var paths = new HashSet<String>();
        for (var operation : operations) {
            if (actual.put(operation.routeCode(), operation) != null || !paths.add(operation.matchKey())) {
                throw new ApiRouteViolation("API_ROUTE_DUPLICATE", "Duplicate HTTP method and path");
            }
        }
        if (singleCode != null && !actual.containsKey(singleCode)) throw ApiRouteViolation.missing();
        var changes = new ArrayList<ApiRoute.Change>();
        int created = 0, calibrated = 0, skipped = 0, stale = 0;
        if (singleCode == null) {
            for (var route : existing) {
                if (route.active() && !actual.containsKey(route.operation().routeCode())) {
                    changes.add(route.withdraw());
                    stale++;
                }
            }
        }
        for (var item : actual.entrySet()) {
            if (singleCode != null && !singleCode.equals(item.getKey())) continue;
            ApiRoute route = current.get(item.getKey());
            if (route == null) {
                changes.add(new ApiRoute.Change(ApiRoute.register(item.getValue()), false));
                created++;
            } else if (singleCode == null && "DISABLED".equals(route.status())) {
                skipped++;
            } else {
                changes.add(route.calibrate(item.getValue()));
                calibrated++;
            }
        }
        return new Plan(List.copyOf(changes), created, calibrated, skipped, stale);
    }

    public record Plan(List<ApiRoute.Change> changes, int created, int calibrated, int skipped, int stale) { }
}
