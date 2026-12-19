package com.ravel.system.application.apiroute;

import com.ravel.system.application.apiroute.command.DisableApiRouteCommand;
import com.ravel.system.application.apiroute.view.SourceSyncResult;
import com.ravel.system.domain.apiroute.*;
import com.ravel.system.domain.apiroute.port.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One transaction per source. Fetch and parse have completed before this boundary. */
@Service
public class RouteCatalogWriter {
    private final ApiRouteRepository routes;
    private final OpenApiSourceRepository sources;

    public RouteCatalogWriter(ApiRouteRepository routes, OpenApiSourceRepository sources) {
        this.routes = routes;
        this.sources = sources;
    }

    @Transactional
    public SourceSyncResult reconcile(OpenApiSource source, ParsedApiDocument document, String singleCode, String actor) {
        var current = sources.find(source.code(), true);
        current.requireVersion(source.version());
        var plan = ApiRouteCatalog.reconcile(routes.catalog(source.code(), true), document.operations(), singleCode);
        plan.changes().forEach(change -> routes.save(change, actor));
        sources.synchronizedDocument(source, document.checksum(), actor);
        return new SourceSyncResult(source.code(), document.operations().size(), plan.created(), plan.calibrated(),
                plan.skipped(), plan.stale(), 0, null);
    }

    @Transactional
    public void disable(DisableApiRouteCommand command) {
        var route = routes.lock(command.routeId());
        routes.save(route.disable(command.expectedVersion()), command.operator());
    }
}
