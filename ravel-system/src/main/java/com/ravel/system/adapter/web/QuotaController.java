package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.common.exception.RavelException;
import com.ravel.system.application.rbac.subscription.QuotaConsumptionService;
import com.ravel.system.application.rbac.subscription.QuotaUsageView;
import com.ravel.system.domain.subscription.QuotaCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/system/quotas")
@PreAuthorize("hasAnyRole('PLATFORM_ADMIN','TENANT_ADMIN')")
public class QuotaController {
    private final QuotaConsumptionService quotas;

    public QuotaController(QuotaConsumptionService quotas) {
        this.quotas = quotas;
    }

    @GetMapping
    public ApiResponse<List<QuotaUsageView>> usage(HttpServletRequest request) {
        return ApiResponse.ok(quotas.listUsage(), traceId(request));
    }

    @PostMapping("/{code}/consume")
    public ApiResponse<Void> consume(@PathVariable String code, @Valid @RequestBody ConsumeRequest request,
                                     HttpServletRequest httpRequest) {
        try {
            quotas.consume(QuotaCode.parse(code), request.amount());
        } catch (IllegalArgumentException exception) {
            throw new RavelException("QUOTA_CODE_INVALID", exception.getMessage());
        }
        return ApiResponse.ok(traceId(httpRequest));
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);
        return value == null ? null : value.toString();
    }

    public record ConsumeRequest(@Positive long amount) {
    }
}
