package com.ravel.system.application.apikey;

import com.ravel.security.context.TenantContext;
import com.ravel.system.application.apikey.command.ReplaceApiKeyRouteGrantsCommand;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.application.apikey.port.ApiKeyRouteQuotaPolicy;
import com.ravel.system.domain.apikey.model.*;
import com.ravel.system.domain.apikey.port.ApiKeyRouteGrantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiKeyAuthorizationApplicationServiceTest {
    @AfterEach void clearTenant() { TenantContext.clear(); }

    @Test void replaceRejectsGrantSetThatExceedsPackageQuota() {
        TenantContext.setTenantId("demo");
        var grants = mock(ApiKeyRouteGrantRepository.class);
        var quota = mock(ApiKeyRouteQuotaPolicy.class);
        var events = mock(ApiKeyEventPublisher.class);
        when(quota.limitFor("demo")).thenReturn(1L);
        when(grants.load("demo", 9)).thenReturn(ApiKeyRouteGrantSet.restore(new ApiKeyId(9), "demo", 0,
                List.of(), new ApiKeyAccess(true, true, true)));
        when(grants.lockActiveRoutes(any())).thenReturn(Set.of(100L, 101L));
        var service = new ApiKeyAuthorizationApplicationService(grants, quota, events, Clock.systemUTC());
        assertThatThrownBy(() -> service.replace(new ReplaceApiKeyRouteGrantsCommand(
                "demo", 9L, List.of(100L, 101L), 0L, "admin")))
                .isInstanceOf(ApiKeyViolation.class).hasMessageContaining("quota");
        verify(grants, never()).save(any(), any());
        verifyNoInteractions(events);
    }
}
