package com.ravel.system.adapter.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ravel.common.api.ApiResponse;
import com.ravel.system.application.rbac.query.UserView;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FieldMaskingResponseBodyAdviceTest {
    private final FieldMaskingResponseBodyAdvice advice =
            new FieldMaskingResponseBodyAdvice(new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void masksFieldsWithoutPermission() throws Exception {
        SecurityContextHolder.clearContext();
        ApiResponse<UserView> body = ApiResponse.ok(
                new UserView(1L, "alice", "Alice", "alice@example.com", "13800138000", "ACTIVE", 2L),
                "trace-1");

        Object masked = advice.beforeBodyWrite(body, null, null, null, null, null);
        String json = new ObjectMapper().registerModule(new JavaTimeModule()).writeValueAsString(masked);

        assertThat(json).contains("\"email\":\"*****************")
                .contains("\"phone\":\"138******00\"");
    }

    @Test
    void masksRecordsInsidePaginatedResponses() {
        SecurityContextHolder.clearContext();
        var user = new UserView(1L, "alice", "Alice", "alice@example.com", "13800138000", "ACTIVE", 2L);
        var page = new com.ravel.system.application.apikey.query.PageResult<>(List.of(user), 1, 1, 25);
        Object masked = advice.beforeBodyWrite(ApiResponse.ok(page, "trace-1"), null, null, null, null, null);
        assertThat(((ApiResponse<?>) masked).data().toString()).contains("138******00").doesNotContain("alice@example.com");
    }

    @Test
    void preservesFieldWhenPermissionIsGranted() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "n/a",
                        List.of(new SimpleGrantedAuthority("PERM_user.email.read"))));
        try {
            UserView user = new UserView(1L, "alice", "Alice", "alice@example.com", "13800138000", "ACTIVE", 2L);
            ApiResponse<UserView> body = ApiResponse.ok(user, "trace-1");
            Object masked = advice.beforeBodyWrite(body, null, null, null, null, null);
            assertThat(((ApiResponse<?>) masked).data().toString()).contains("alice@example.com");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void keepsCollectionResponseAsAJavaListForSpringBoot4Serialization() {
        SecurityContextHolder.clearContext();
        ApiResponse<List<UserView>> body = ApiResponse.ok(List.of(
                new UserView(1L, "alice", "Alice", "alice@example.com", "13800138000", "ACTIVE", 2L)),
                "trace-1");

        Object masked = advice.beforeBodyWrite(body, null, null, null, null, null);

        assertThat(((ApiResponse<?>) masked).data()).isInstanceOf(List.class);
        assertThat((List<?>) ((ApiResponse<?>) masked).data()).hasSize(1);
    }
}
