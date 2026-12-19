package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.usage.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/system/api-usage")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')")
public class ApiUsageController {
    private final ApiUsageQueryService usage;
    public ApiUsageController(ApiUsageQueryService usage) { this.usage = usage; }
    @GetMapping
    public ApiResponse<ApiUsageSummaryView> query(@RequestParam(defaultValue = "7d") String range, HttpServletRequest request) {
        return ApiResponse.ok(usage.query(new ApiUsageQuery(range)), traceId(request));
    }
    private String traceId(HttpServletRequest request) { Object value = request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE); return value == null ? null : value.toString(); }
}
