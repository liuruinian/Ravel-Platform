package com.ravel.system.application.apiroute.view;

import com.ravel.system.domain.apiroute.ApiRoute;
import java.util.List;

public record ApiRoutePreviewView(String sourceCode, String checksum, int discovered, int skipped, List<Item> changes) {
    public record Item(String routeCode, String method, String path, String operationId, String action) {
        public static Item from(ApiRoute.Change change) {
            var route = change.route();
            var operation = route.operation();
            String action = change.revokeGrants() ? "WITHDRAW" : route.id() == 0 ? "CREATE" : "CALIBRATE";
            return new Item(operation.routeCode(), operation.method(), operation.path(), operation.operationId(), action);
        }
    }
}
