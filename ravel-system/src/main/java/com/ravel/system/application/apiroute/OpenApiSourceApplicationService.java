package com.ravel.system.application.apiroute;

import com.ravel.system.application.apiroute.command.*;
import com.ravel.system.application.apiroute.port.OpenApiDocumentClient;
import com.ravel.system.domain.apiroute.OpenApiSource;
import com.ravel.system.domain.apiroute.port.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OpenApiSourceApplicationService {
    private final OpenApiSourceRepository sources;
    private final ApiRouteRepository routes;
    private final OpenApiDocumentClient documents;

    public OpenApiSourceApplicationService(OpenApiSourceRepository sources, ApiRouteRepository routes,
                                           OpenApiDocumentClient documents) {
        this.sources = sources;
        this.routes = routes;
        this.documents = documents;
    }

    public void create(CreateOpenApiSourceCommand command) {
        var source = OpenApiSource.create(command.sourceCode(), command.settings());
        documents.validate(source);
        sources.insert(source, command.operator());
    }

    public void update(UpdateOpenApiSourceCommand command) {
        var source = sources.find(command.sourceCode(), false);
        source.edit(command.expectedVersion(), command.settings());
        documents.validate(source);
        sources.save(source, command.operator());
    }

    @Transactional
    public void remove(DeleteOpenApiSourceCommand command) {
        var source = sources.find(command.sourceCode(), true);
        source.remove(command.expectedVersion(), routes.activeCount(command.sourceCode()));
        sources.save(source, command.operator());
    }
}
