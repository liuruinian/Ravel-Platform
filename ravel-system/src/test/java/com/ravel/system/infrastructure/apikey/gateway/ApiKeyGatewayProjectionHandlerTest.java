package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.client.ApisixAdminClient;
import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.apikey.model.ApiKeyAccess;
import com.ravel.system.domain.apikey.model.EncryptedApiSecret;
import com.ravel.system.domain.apikey.port.ApiKeySecretProtector;
import org.junit.jupiter.api.*;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiKeyGatewayProjectionHandlerTest {
    private final ApiKeySecretProtector secrets = mock(ApiKeySecretProtector.class);
    private final ApisixAdminClient target = mock(ApisixAdminClient.class);
    private final ApiKeyGatewayProjectionHandler handler = new ApiKeyGatewayProjectionHandler(null, secrets);

    @BeforeEach void tenant() { TenantContext.setTenantId("test"); }
    @AfterEach void clear() { TenantContext.clear(); }

    @Test void cannotRestoreOrDecryptRevokedCredentials() {
        for (int n = 0; n < 6; n++) {
            var state = new ApiKeyGatewayProjectionHandler.State("test", "app", "AK:v1:x", n == 0, n != 1, n != 2,
                    new ApiKeyAccess(n != 3, n != 4, n != 5), 1, 4, List.of("rv-test"));
            var change = handler.project(state);
            assertThat(change.version()).isEqualTo(4);
            change.send().accept(target);
        }
        verify(target, times(6)).deleteConsumer("app", "test");
        verifyNoMoreInteractions(target);
        verifyNoInteractions(secrets);
    }

    @Test void secretIsReadOnlyWhenAnAuthorizedTargetNeedsDelivery() {
        var state = new ApiKeyGatewayProjectionHandler.State("test", "app", "AK:v2:x", false, true, true,
                new ApiKeyAccess(true, true, true), 7, 2, List.of("rv-test"));
        var change = handler.project(state);
        verifyNoInteractions(secrets);
        assertThat(change.version()).isEqualTo(7);
        when(secrets.decrypt(EncryptedApiSecret.of("AK:v2:x"))).thenReturn("temporary");
        change.send().accept(target);
        verify(target).upsertConsumer(argThat(c -> c.labels().get("ravel_api_routes").contains("rv-test")));
        TenantContext.setTenantId("other");
        assertThatThrownBy(() -> handler.project(state)).isInstanceOf(IllegalArgumentException.class);
        assertThat(state.toString()).doesNotContain("AK:v2:x");
    }
}
