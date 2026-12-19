package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.apikey.ApiKeyApplicationService;
import com.ravel.system.application.apikey.ApiKeyAuthorizationApplicationService;
import com.ravel.system.application.apikey.command.*;
import com.ravel.system.application.apikey.query.*;
import com.ravel.system.application.apikey.view.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/api-keys")
public class ApiKeyController extends GatewayEndpoint {
    private final ApiKeyApplicationService keys;
    private final ApiKeyAuthorizationApplicationService grants;
    private final ApiKeyQueryRepository queries;
    private final ApiKeyAuthorizationQueryRepository selections;

    public ApiKeyController(ApiKeyApplicationService keys, ApiKeyAuthorizationApplicationService grants,
                            ApiKeyQueryRepository queries, ApiKeyAuthorizationQueryRepository selections) {
        this.keys = keys;
        this.grants = grants;
        this.queries = queries;
        this.selections = selections;
    }

    @GetMapping
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:read')")
    public ApiResponse<PageResult<ApiKeyView>> list(@RequestParam(required = false) String tenantId,
            @RequestParam(defaultValue = "") @Size(max = 128) String keyword,
            @RequestParam(defaultValue = "ALL") @Pattern(regexp = "ALL|ENABLED|DISABLED") String status,
            @RequestParam(defaultValue = "ALL") @Pattern(regexp = "ALL|BOUND|PENDING|FAILED") String group,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(200) int size, HttpServletRequest request) {
        return ok(queries.page(new ListApiKeysQuery(tenant(tenantId), keyword, status, group, page, size)), request);
    }

    @GetMapping("/summary")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:read')")
    public ApiResponse<ApiKeySummaryView> summary(@RequestParam(required = false) String tenantId, HttpServletRequest request) {
        return ok(queries.summary(new GetApiKeySummaryQuery(tenant(tenantId))), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:read')")
    public ApiResponse<ApiKeyView> detail(@PathVariable @Positive long id,
            @RequestParam(required = false) String tenantId, HttpServletRequest request) {
        return ok(queries.find(new GetApiKeyDetailQuery(tenant(tenantId), id)), request);
    }

    @PostMapping
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:create')")
    public ApiResponse<ApiKeyCreatedView> create(@Valid @RequestBody CreateRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ok(keys.create(new CreateApiKeyCommand(body.tenantId(), body.profile().command(), body.appKey(), actor())), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:update')")
    public ApiResponse<ApiKeyView> edit(@PathVariable @Positive long id, @Valid @RequestBody EditRequest body,
                                       HttpServletRequest request) {
        return ok(keys.update(new UpdateApiKeyProfileCommand(body.tenantId(), id, body.profile().command(),
                body.expectedVersion(), actor())), request);
    }

    @PostMapping("/{id}/bind")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:bind')")
    public ApiResponse<ApiKeyView> bind(@PathVariable @Positive long id, @Valid @RequestBody BindRequest body,
                                       HttpServletRequest request) {
        return ok(keys.bind(new BindApiKeyUserCommand(body.tenantId(), id, body.userId(), body.expectedVersion(), actor())), request);
    }

    @PostMapping("/{id}/unbind")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:bind')")
    public ApiResponse<ApiKeyView> unbind(@PathVariable @Positive long id, @Valid @RequestBody VersionRequest body,
                                       HttpServletRequest request) {
        return ok(keys.unbind(new UnbindApiKeyUserCommand(body.tenantId(), id, body.expectedVersion(), actor())), request);
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:update')")
    public ApiResponse<ApiKeyView> disable(@PathVariable @Positive long id, @Valid @RequestBody VersionRequest body,
                                       HttpServletRequest request) {
        return ok(keys.disable(new DisableApiKeyCommand(body.tenantId(), id, body.expectedVersion(), actor())), request);
    }

    @PostMapping("/{id}/enable")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:update')")
    public ApiResponse<ApiKeyView> enable(@PathVariable @Positive long id, @Valid @RequestBody VersionRequest body,
                                       HttpServletRequest request) {
        return ok(keys.enable(new EnableApiKeyCommand(body.tenantId(), id, body.expectedVersion(), actor())), request);
    }

    @PostMapping("/{id}/rotate-secret")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:rotate')")
    public ApiResponse<ApiKeyRotationView> rotate(@PathVariable @Positive long id, @Valid @RequestBody VersionRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return ok(keys.rotateSecret(new RotateApiKeySecretCommand(body.tenantId(), id, body.expectedVersion(), actor())), request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:delete')")
    public ApiResponse<Void> delete(@PathVariable @Positive long id, @RequestParam @NotBlank String tenantId,
                                   @RequestParam @PositiveOrZero long expectedVersion, HttpServletRequest request) {
        keys.delete(new DeleteApiKeyCommand(tenantId, id, expectedVersion, actor()));
        return ok(null, request);
    }

    @GetMapping("/{id}/routes")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:read')")
    public ApiResponse<ApiKeyAuthorizationView> selection(@PathVariable @Positive long id,
            @RequestParam(required = false) String tenantId, HttpServletRequest request) {
        return ok(selections.selection(new ListApiKeyAuthorizedRoutesQuery(tenant(tenantId), id)), request);
    }

    @PutMapping("/{id}/routes")
    @PreAuthorize("@apiAccess.can(authentication, 'api-key:authorize')")
    public ApiResponse<ApiKeyAuthorizationView> authorize(@PathVariable @Positive long id,
            @Valid @RequestBody AuthorizationRequest body, HttpServletRequest request) {
        return ok(grants.replace(new ReplaceApiKeyRouteGrantsCommand(body.tenantId(), id, body.routeIds(),
                body.expectedVersion(), actor())), request);
    }

    public record Profile(@NotBlank @Size(max=64) String customerCode, @NotBlank @Size(max=128) String customerName,
                          @Size(max=32) String customerType, @Size(max=64) String contactPerson,
                          @Size(max=32) String contactPhone, @Email @Size(max=128) String contactEmail,
                          @Size(max=64) String region, @Size(max=500) String remark) {
        ApiKeyProfile command() {
            return new ApiKeyProfile(customerCode, customerName, customerType, contactPerson, contactPhone, contactEmail, region, remark);
        }
    }
    public record CreateRequest(@NotBlank String tenantId, @NotNull @Valid Profile profile,
                                @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,128}") String appKey) { }
    public record EditRequest(@NotBlank String tenantId, @NotNull @Valid Profile profile,
                              @NotNull @PositiveOrZero Long expectedVersion) { }
    public record BindRequest(@NotBlank String tenantId, @Positive long userId,
                              @NotNull @PositiveOrZero Long expectedVersion) { }
    public record VersionRequest(@NotBlank String tenantId, @NotNull @PositiveOrZero Long expectedVersion) { }
    public record AuthorizationRequest(@NotBlank String tenantId, @NotNull @Size(max=10000) List<@NotNull @Positive Long> routeIds,
                                       @NotNull @PositiveOrZero Long expectedVersion) { }
}
