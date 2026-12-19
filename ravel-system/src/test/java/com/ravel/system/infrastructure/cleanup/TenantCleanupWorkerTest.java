package com.ravel.system.infrastructure.cleanup;

import com.ravel.system.infrastructure.persistence.TenantPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantCleanupWorkerTest {
    @Mock
    TenantCleanupMapper mapper;

    @Test
    void removesTenantScopedDataBeforeTenantRecord() {
        TenantPO tenant = new TenantPO();
        tenant.setId("expired");
        when(mapper.selectDueTenants(20)).thenReturn(List.of(tenant));
        TenantCleanupWorker worker = new TenantCleanupWorker(mapper, 20);

        worker.purgeExpiredTenants();

        InOrder order = inOrder(mapper);
        order.verify(mapper).deleteRolePermissions("expired");
        order.verify(mapper).deleteUserRoles("expired");
        order.verify(mapper).deleteRoleMenus("expired");
        order.verify(mapper).purgeApiKeyGrants("expired");
        order.verify(mapper).anonymizeApiKeys("expired");
        order.verify(mapper).deleteOutboxEvents("expired");
        order.verify(mapper).deleteInboxEvents("expired");
        order.verify(mapper).clearOrganizationParents("expired");
        order.verify(mapper).clearMenuParents("expired");
        order.verify(mapper).deleteTenant("expired");
    }
}
