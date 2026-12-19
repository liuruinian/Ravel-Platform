package com.ravel.system.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.rbac.query.FieldMaskRule;
import com.ravel.system.domain.iam.FieldMaskPolicy;
import com.ravel.system.domain.iam.FieldMaskStrategy;
import com.ravel.system.domain.iam.FieldMasker;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.AbstractJacksonHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ControllerAdvice
public class FieldMaskingResponseBodyAdvice implements ResponseBodyAdvice<Object> {
    private final ObjectMapper objectMapper;

    public FieldMaskingResponseBodyAdvice(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(MethodParameter returnType,
                            Class<? extends HttpMessageConverter<?>> converterType) {
        return AbstractJacksonHttpMessageConverter.class.isAssignableFrom(converterType)
                && ApiResponse.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  org.springframework.http.server.ServerHttpRequest request,
                                  org.springframework.http.server.ServerHttpResponse response) {
        if (!(body instanceof ApiResponse<?> envelope) || envelope.data() == null) {
            return body;
        }
        Object maskedData = maskValue(envelope.data());
        return new ApiResponse<>(envelope.success(), maskedData, envelope.error(), envelope.traceId(), envelope.timestamp());
    }

    /**
     * Return ordinary Java collections instead of Jackson 2 JsonNode values.
     * Spring Boot 4 writes responses with Jackson 3, and a Jackson 2 ArrayNode
     * would otherwise be treated as a bean and serialized as metadata fields.
     */
    private Object maskValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::maskValue).toList();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, item) -> result.put(String.valueOf(key), maskValue(item)));
            return result;
        }
        if (isSimpleValue(value)) {
            return value;
        }
        Map<String, Object> object = objectMapper.convertValue(value, new TypeReference<>() {
        });
        // Jackson has already erased the item types in a page. Traverse the original records
        // before returning their serialized fields so embedded mask annotations still apply.
        if (value.getClass().isRecord()) {
            for (RecordComponent component : value.getClass().getRecordComponents()) {
                if (!object.containsKey(component.getName())) continue;
                Object nested;
                try {
                    nested = component.getAccessor().invoke(value);
                } catch (ReflectiveOperationException inaccessible) {
                    throw new IllegalStateException("Cannot apply field policy", inaccessible);
                }
                if (nested instanceof Record || nested instanceof Collection<?> || nested instanceof Map<?, ?>) {
                    object.put(component.getName(), maskValue(nested));
                }
            }
        }
        for (RuleBinding binding : rules(value.getClass())) {
            FieldMaskRule rule = binding.rule();
            if (!object.containsKey(binding.fieldName())) {
                continue;
            }
            if (hasPermission(rule.permission())) {
                continue;
            }
            String fieldName = binding.fieldName();
            Object field = object.get(fieldName);
            if (field == null || field instanceof Collection<?> || field instanceof Map<?, ?>) {
                continue;
            }
            FieldMaskStrategy strategy = FieldMaskStrategy.valueOf(rule.strategy().toUpperCase());
            FieldMaskPolicy policy = new FieldMaskPolicy(fieldName, strategy, rule.prefix(), rule.suffix(), rule.replacement());
            object.put(fieldName, FieldMasker.apply(policy, String.valueOf(field)));
        }
        return object;
    }

    private boolean isSimpleValue(Object value) {
        return value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character
                || value instanceof java.time.temporal.TemporalAccessor
                || value instanceof java.util.UUID
                || value.getClass().isEnum();
    }

    private List<RuleBinding> rules(Class<?> type) {
        List<RuleBinding> bindings = new ArrayList<>();
        if (!type.isRecord()) return bindings;
        for (RecordComponent component : type.getRecordComponents()) {
            FieldMaskRule rule = component.getAnnotation(FieldMaskRule.class);
            if (rule != null) bindings.add(new RuleBinding(component.getName(), rule));
        }
        return bindings;
    }

    private boolean hasPermission(String permission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) return false;
        return authentication.getAuthorities().stream().anyMatch(authority ->
                ("ROLE_PLATFORM_ADMIN".equals(authority.getAuthority())
                        && com.ravel.security.context.TenantContext.getExecutionContext() != null
                        && com.ravel.security.context.TenantContext.requireExecutionContext().platformScope())
                        || ("PERM_" + permission).equals(authority.getAuthority()));
    }

    private record RuleBinding(String fieldName, FieldMaskRule rule) {
    }
}
