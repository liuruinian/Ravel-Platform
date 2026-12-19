package com.ravel.system.adapter.web;

import com.ravel.common.api.ApiResponse;
import com.ravel.system.domain.apikey.model.ApiKeyViolation;
import com.ravel.system.domain.apiroute.ApiRouteViolation;
import org.springframework.web.bind.MethodArgumentNotValidException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = GatewayEndpoint.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayExceptionAdvice {
    @ExceptionHandler(ApiKeyViolation.class)
    ResponseEntity<ApiResponse<Void>> domain(ApiKeyViolation error, HttpServletRequest request) {
        int status = switch (error.code()) {
            case "TENANT_ACCESS_DENIED" -> 403;
            case "API_KEY_NOT_FOUND", "GATEWAY_SYNC_NOT_FOUND" -> 404;
            case "API_KEY_VERSION_CONFLICT", "API_KEY_GRANT_VERSION_CONFLICT", "API_KEY_DUPLICATE", "GATEWAY_SYNC_CONFLICT" -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(ApiResponse.failure(error.code(), error.getMessage(), GatewayEndpoint.traceId(request)));
    }

    @ExceptionHandler(ApiRouteViolation.class)
    ResponseEntity<ApiResponse<Void>> route(ApiRouteViolation error, HttpServletRequest request) {
        int status = switch (error.code()) {
            case "API_ROUTE_NOT_FOUND" -> 404;
            case "API_ROUTE_CONFLICT", "API_ROUTE_DUPLICATE", "OPENAPI_SOURCE_DUPLICATE", "OPENAPI_ACTIVE_ROUTES" -> 409;
            case "OPENAPI_DNS_FAILED", "OPENAPI_FETCH_FAILED" -> 502;
            default -> 400;
        };
        return ResponseEntity.status(status).body(ApiResponse.failure(error.code(), error.getMessage(), GatewayEndpoint.traceId(request)));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiResponse<Void>> forbidden(HttpServletRequest request) {
        return ResponseEntity.status(403).body(ApiResponse.failure("ACCESS_DENIED", "Insufficient permissions",
                GatewayEndpoint.traceId(request)));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, HandlerMethodValidationException.class, MethodArgumentNotValidException.class,
            MethodArgumentTypeMismatchException.class, ServletRequestBindingException.class})
    ResponseEntity<ApiResponse<Void>> invalid(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiResponse.failure("VALIDATION_ERROR", "Invalid request parameters",
                GatewayEndpoint.traceId(request)));
    }
}
