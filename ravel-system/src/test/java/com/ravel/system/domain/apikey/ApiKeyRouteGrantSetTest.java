package com.ravel.system.domain.apikey;

import com.ravel.system.domain.apikey.model.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import static org.assertj.core.api.Assertions.*;

class ApiKeyRouteGrantSetTest {
    @Test void tenantAndVersionAndActiveRouteAreMandatory() {
        var grants = ApiKeyRouteGrantSet.restore(new ApiKeyId(1), "a", 5, List.of(), new ApiKeyAccess(true, true, true));
        assertThatThrownBy(() -> grants.replaceAll("b", List.of(), 5, 4, Set.of(), Instant.EPOCH))
                .isInstanceOf(ApiKeyViolation.class);
        assertThatThrownBy(() -> grants.replaceAll("a", List.of(), 4, 4, Set.of(), Instant.EPOCH))
                .hasMessageContaining("version");
        assertThatThrownBy(() -> grants.replaceAll("a", List.of(3L), 5, 4, Set.of(), Instant.EPOCH))
                .hasMessageContaining("unavailable");
        var event = grants.replaceAll("a", List.of(2L, 2L), 5, 1, Set.of(2L), Instant.EPOCH);
        assertThat(event.version()).isEqualTo(6);
        assertThat(event.routeIds()).containsExactly(2L);
    }

    @Test void allowsRevocationButNoNewGrantsAfterExpiry() {
        var grants = ApiKeyRouteGrantSet.restore(new ApiKeyId(2), "a", 0, List.of(1L), new ApiKeyAccess(true, false, true));
        assertThatThrownBy(() -> grants.replaceAll("a", List.of(2L), 0, 1, Set.of(2L), Instant.EPOCH))
                .hasMessageContaining("subscription");
        grants.replaceAll("a", List.of(), 0, 0, Set.of(), Instant.EPOCH);
        assertThat(grants.selection()).isEmpty();
        assertThat(grants.version()).isOne();
    }

    @Test void invalidIdentityNeverBecomesEffective() {
        for (int flags = 0; flags < 64; flags++) {
            var access = new ApiKeyAccess((flags & 1) > 0, (flags & 2) > 0, (flags & 4) > 0);
            String reason = access.reason((flags & 8) == 0, (flags & 16) > 0, (flags & 32) > 0, 1);
            assertThat(reason.equals("AUTHORIZED")).isEqualTo(flags == 63);
        }
        assertThat(new ApiKeyAccess(true, true, true).reason(false, true, true, 0)).isEqualTo("NO_GRANTS");
    }
}
