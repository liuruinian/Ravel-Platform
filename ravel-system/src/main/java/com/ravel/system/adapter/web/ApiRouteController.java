package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.apikey.query.PageResult;
import com.ravel.system.application.apiroute.*;
import com.ravel.system.application.apiroute.command.*;
import com.ravel.system.application.apiroute.query.*;
import com.ravel.system.application.apiroute.view.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/system/api-routes")
public class ApiRouteController extends GatewayEndpoint {
    private final ApiRouteQueryRepository queries;
    private final ApiRouteApplicationService service;
    private final RouteCatalogWriter writer;

    public ApiRouteController(ApiRouteQueryRepository queries, ApiRouteApplicationService service, RouteCatalogWriter writer) {
        this.queries = queries;
        this.service = service;
        this.writer = writer;
    }

    @GetMapping
    @PreAuthorize("@apiAccess.can(authentication, 'api-route:read')")
    public ApiResponse<PageResult<ApiRouteView>> list(@RequestParam(defaultValue="") @Size(max=128) String serviceName,
            @RequestParam(defaultValue="") @Size(max=256) String keyword,
            @RequestParam(defaultValue="ALL") @Pattern(regexp="ALL|ACTIVE|STALE|DISABLED") String status,
            @RequestParam(defaultValue="1") @Positive int page, @RequestParam(defaultValue="25") @Min(1) @Max(200) int size,
            HttpServletRequest request) {
        return ok(queries.list(new ListApiRoutesQuery(serviceName,keyword,status,page,size)),request);
    }

    @GetMapping("/{id}/sync-status")
    @PreAuthorize("@apiAccess.platform(authentication, 'api-route:sync')")
    public ApiResponse<ApiRouteSyncStatusView> status(@PathVariable @Positive long id, HttpServletRequest request) {
        return ok(queries.status(new GetApiRouteSyncStatusQuery(id)),request);
    }

    @PostMapping
    @PreAuthorize("@apiAccess.platform(authentication, 'api-route:sync')")
    public ApiResponse<SourceSyncResult> register(@Valid @RequestBody Registration body, HttpServletRequest request) {
        return ok(service.register(new RegisterApiRouteCommand(body.sourceCode(),body.routeCode(),body.confirmed(),actor())),request);
    }

    @PostMapping("/sync")
    @PreAuthorize("@apiAccess.platform(authentication, 'api-route:sync')")
    public ApiResponse<ApiRouteSyncSummaryView> sync(@Valid @RequestBody Sync body, HttpServletRequest request) {
        return ok(service.sync(new SyncApiRoutesCommand(body.sourceCode(),body.confirmed(),body.expectedChecksum(),actor())),request);
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("@apiAccess.platform(authentication, 'api-route:sync')")
    public ApiResponse<ApiRouteView> disable(@PathVariable @Positive long id, @Valid @RequestBody Disable body,
                                              HttpServletRequest request) {
        writer.disable(new DisableApiRouteCommand(id,body.expectedVersion(),actor()));
        return ok(queries.status(new GetApiRouteSyncStatusQuery(id)).route(), request);
    }

    public record Registration(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,128}") String sourceCode,
                               @NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,64}") String routeCode,
                               @AssertTrue boolean confirmed) { }
    public record Sync(@Pattern(regexp="[A-Za-z0-9_-]{1,128}") String sourceCode, @AssertTrue boolean confirmed,
                       @Pattern(regexp="[a-f0-9]{64}") String expectedChecksum) { }
    public record Disable(@NotNull @PositiveOrZero Long expectedVersion) { }
}
