package com.ravel.system.domain.apiroute;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class ApiRouteTest {
    private final OpenApiOperation operation = OpenApiOperation.of("orders", "list", "GET", "/orders/{id}",
            "orders-service", "https://api.example.org");

    @Test void identityChangesWithMethodOrPathAndAlwaysRequiresHmacAndAcl() {
        var route = ApiRoute.register(operation);
        assertThat(route.authRequired()).isTrue();
        assertThat(route.aclEnabled()).isTrue();
        assertThat(route.operation().routeCode()).matches("rv-[A-Za-z0-9_-]{1,61}");
        assertThat(operation.routeCode()).isNotEqualTo(OpenApiOperation.of("orders", "list", "POST",
                "/orders/{id}", "orders-service", "https://api.example.org").routeCode());
        assertThat(operation.routeCode()).isNotEqualTo(OpenApiOperation.of("orders", "list", "GET",
                "/orders/v2/{id}", "orders-service", "https://api.example.org").routeCode());
        assertThatThrownBy(() -> route.disable(100)).isInstanceOf(ApiRouteViolation.class);
    }

    @Test void withdrawnRoutesLoseTheirGrantsAndManualDisableIsSticky() {
        var route = ApiRoute.restore(1, operation, "ACTIVE", 2);
        var plan = ApiRouteCatalog.reconcile(List.of(route), List.of(), null);
        assertThat(plan.stale()).isEqualTo(1);
        assertThat(plan.changes().getFirst().revokeGrants()).isTrue();
        assertThat(route.status()).isEqualTo("STALE");
        var disabled = ApiRoute.restore(2, operation, "ACTIVE", 1);
        assertThat(disabled.disable(1).revokeGrants()).isTrue();
        var auto = ApiRouteCatalog.reconcile(List.of(disabled), List.of(operation), null);
        assertThat(auto.skipped()).isOne();
        assertThat(auto.changes()).isEmpty();
        var manual = ApiRouteCatalog.reconcile(List.of(disabled), List.of(operation), operation.routeCode());
        assertThat(manual.calibrated()).isOne();
        assertThat(disabled.status()).isEqualTo("ACTIVE");
    }

    @Test void reactivationAdvancesTheAclRevisionWithoutChangingTheRouteId() {
        var route = ApiRoute.restore(7, operation, "ACTIVE", 2, 0);
        route.calibrate(operation);
        assertThat(route.aclRevision()).isZero();
        route.withdraw();
        route.calibrate(operation);
        assertThat(route.aclRevision()).isEqualTo(5);
        var restored = ApiRoute.restore(7, operation, route.status(), route.version(), route.aclRevision());
        restored.calibrate(operation);
        assertThat(restored.aclRevision()).isEqualTo(5);
        restored.disable(6);
        restored.calibrate(operation);
        assertThat(restored.aclRevision()).isEqualTo(8);
        assertThat(restored.operation().routeCode()).isEqualTo(operation.routeCode());
        assertThatThrownBy(() -> ApiRoute.restore(7,operation,"ACTIVE",2,3)).isInstanceOf(ApiRouteViolation.class);
    }

    @Test void sourceRequiresConfirmationAndCannotDisappearWithLiveRoutes() {
        var settings = new OpenApiSettings("Orders", "orders", "https://api.example.org/openapi.json", null, true);
        var source = OpenApiSource.create("orders", settings);
        assertThatThrownBy(() -> source.requireSync(false)).isInstanceOf(ApiRouteViolation.class);
        assertThatThrownBy(() -> source.remove(0, 2)).isInstanceOf(ApiRouteViolation.class);
        assertThatThrownBy(() -> source.edit(3, settings)).isInstanceOf(ApiRouteViolation.class);
        assertThatThrownBy(() -> new OpenApiSettings("Orders", "orders", settings.documentUrl(), "token-secret", true))
                .isInstanceOf(ApiRouteViolation.class);
    }
}
