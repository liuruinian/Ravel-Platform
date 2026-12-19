package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.apikey.GatewaySyncApplicationService;
import com.ravel.system.application.apikey.command.*;
import com.ravel.system.application.apikey.query.*;
import com.ravel.system.application.apikey.view.GatewaySyncFailureView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/system/api-gateway-sync/failures")
@PreAuthorize("@apiAccess.platform(authentication, 'api-gateway-sync:manage')")
public class ApiGatewaySyncController extends GatewayEndpoint {
    private final GatewaySyncApplicationService commands;
    private final GatewaySyncQueryRepository queries;

    public ApiGatewaySyncController(GatewaySyncApplicationService commands, GatewaySyncQueryRepository queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @GetMapping
    public ApiResponse<PageResult<GatewaySyncFailureView>> list(@RequestParam(defaultValue="1") @Positive int page,
            @RequestParam(defaultValue="25") @Min(1) @Max(200) int size, HttpServletRequest request) {
        return ok(queries.listFailures(new ListApiGatewaySyncFailuresQuery(page, size)), request);
    }

    @PostMapping("/{id}/retry")
    public ApiResponse<Void> retry(@PathVariable UUID id, HttpServletRequest request) {
        commands.retry(new RetryApiKeyGatewaySyncCommand(id, actor()));
        return ok(null, request);
    }

    @PostMapping("/{id}/replay")
    public ApiResponse<Void> replay(@PathVariable UUID id, HttpServletRequest request) {
        commands.replay(new ReplayApiKeyGatewayDeadLetterCommand(id, actor()));
        return ok(null, request);
    }
}
