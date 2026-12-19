package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.common.web.TraceIdFilter;
import com.ravel.security.context.TenantContext;
import jakarta.servlet.http.HttpServletRequest;

abstract class GatewayEndpoint {
    protected static String tenant(String requested) {
        return requested == null ? TenantContext.requireTenantId() : requested;
    }

    protected static String actor() {
        return TenantContext.requireExecutionContext().actorId();
    }

    protected static String traceId(HttpServletRequest request) {
        return (String) request.getAttribute(TraceIdFilter.TRACE_ID_ATTRIBUTE);
    }

    protected static <T> ApiResponse<T> ok(T data, HttpServletRequest request) {
        return ApiResponse.ok(data, traceId(request));
    }
}
