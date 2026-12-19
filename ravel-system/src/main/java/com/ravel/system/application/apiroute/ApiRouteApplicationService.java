package com.ravel.system.application.apiroute;

import com.ravel.system.application.apiroute.command.*;
import com.ravel.system.application.apiroute.port.*;
import com.ravel.system.application.apiroute.query.PreviewApiRoutesQuery;
import com.ravel.system.application.apiroute.view.*;
import com.ravel.system.domain.apiroute.*;
import com.ravel.system.domain.apiroute.port.*;
import org.springframework.stereotype.Service;

@Service
public class ApiRouteApplicationService {
    private final OpenApiSourceRepository sources;
    private final ApiRouteRepository routes;
    private final OpenApiDocumentClient documents;
    private final ApiDocumentParser parser;
    private final RouteCatalogWriter writer;

    public ApiRouteApplicationService(OpenApiSourceRepository sources, ApiRouteRepository routes,
                                      OpenApiDocumentClient documents, ApiDocumentParser parser, RouteCatalogWriter writer) {
        this.sources = sources;
        this.routes = routes;
        this.documents = documents;
        this.parser = parser;
        this.writer = writer;
    }

    public ApiRouteSyncSummaryView sync(SyncApiRoutesCommand command) {
        ApiRouteViolation.requireConfirmation(command.confirmed());
        var results = sources.enabled(command.sourceCode()).stream().map(source -> synchronize(source, command)).toList();
        return ApiRouteSyncSummaryView.summarize(results);
    }

    private SourceSyncResult synchronize(OpenApiSource source, SyncApiRoutesCommand command) {
        try {
            var document = read(source);
            document.requireChecksum(command.expectedChecksum());
            return writer.reconcile(source, document, null, command.operator());
        } catch (ApiRouteViolation failure) {
            sources.recordFailure(source, failure.code(), command.operator());
            return new SourceSyncResult(source.code(), 0, 0, 0, 0, 0, 1, failure.code());
        }
    }

    public SourceSyncResult register(RegisterApiRouteCommand command) {
        var source = sources.find(command.sourceCode(), false);
        source.requireSync(command.confirmed());
        return writer.reconcile(source, read(source), command.routeCode(), command.operator());
    }

    public ApiRoutePreviewView preview(PreviewApiRoutesQuery query) {
        var source = sources.find(query.sourceCode(), false);
        var document = read(source);
        var plan = ApiRouteCatalog.reconcile(routes.catalog(source.code(), false), document.operations(), null);
        return new ApiRoutePreviewView(source.code(), document.checksum(), document.operations().size(), plan.skipped(),
                plan.changes().stream().map(ApiRoutePreviewView.Item::from).toList());
    }

    private ParsedApiDocument read(OpenApiSource source) {
        source.requireEnabled();
        return parser.parse(documents.fetch(source), source);
    }
}
