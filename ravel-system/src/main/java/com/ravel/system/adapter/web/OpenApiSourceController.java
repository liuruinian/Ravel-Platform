package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.apiroute.*;
import com.ravel.system.application.apiroute.command.*;
import com.ravel.system.application.apiroute.query.*;
import com.ravel.system.application.apiroute.view.*;
import com.ravel.system.domain.apiroute.OpenApiSettings;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/system/openapi-sources")
@PreAuthorize("@apiAccess.platform(authentication, 'api-route:sync')")
public class OpenApiSourceController extends GatewayEndpoint {
    private static final String CODE = "[A-Za-z0-9_-]{1,128}";
    private final OpenApiSourceApplicationService sources;
    private final ApiRouteQueryRepository queries;
    private final ApiRouteApplicationService routes;

    public OpenApiSourceController(OpenApiSourceApplicationService sources, ApiRouteQueryRepository queries,
                                   ApiRouteApplicationService routes) {
        this.sources = sources;
        this.queries = queries;
        this.routes = routes;
    }

    @GetMapping
    public ApiResponse<List<OpenApiSourceView>> list(@RequestParam(defaultValue="false") boolean enabledOnly,
                                                      HttpServletRequest request) {
        return ok(queries.sources(new ListOpenApiSourcesQuery(enabledOnly)), request);
    }

    @PostMapping
    public ApiResponse<Void> create(@Valid @RequestBody Creation body, HttpServletRequest request) {
        sources.create(new CreateOpenApiSourceCommand(body.sourceCode(),body.settings().value(),actor()));
        return ok(null,request);
    }

    @PutMapping("/{code}")
    public ApiResponse<Void> update(@PathVariable @Pattern(regexp=CODE) String code, @Valid @RequestBody Update body,
                                     HttpServletRequest request) {
        sources.update(new UpdateOpenApiSourceCommand(code,body.settings().value(),body.expectedVersion(),actor()));
        return ok(null, request);
    }

    @DeleteMapping("/{code}")
    public ApiResponse<Void> delete(@PathVariable @Pattern(regexp=CODE) String code,
                                     @RequestParam @PositiveOrZero long expectedVersion, HttpServletRequest request) {
        sources.remove(new DeleteOpenApiSourceCommand(code,expectedVersion,actor()));
        return ok(null,request);
    }

    @PostMapping("/{code}/preview")
    public ApiResponse<ApiRoutePreviewView> preview(@PathVariable @Pattern(regexp=CODE) String code,
                                                     HttpServletRequest request) {
        return ok(routes.preview(new PreviewApiRoutesQuery(code)),request);
    }

    public record Settings(@NotBlank @Size(max=256) String displayName, @NotBlank @Size(max=128) String serviceName,
                           @NotBlank @Size(max=1024) String documentUrl, @Size(max=128) String credentialSecretRef,
                           @NotNull Boolean enabled) {
        OpenApiSettings value() {
            return new OpenApiSettings(displayName,serviceName,documentUrl,credentialSecretRef,enabled);
        }
    }
    public record Creation(@NotBlank @Pattern(regexp=CODE) String sourceCode, @NotNull @Valid Settings settings) { }
    public record Update(@NotNull @PositiveOrZero Long expectedVersion, @NotNull @Valid Settings settings) { }
}
