package com.ravel.system.infrastructure.cleanup;

import com.ravel.system.infrastructure.persistence.TenantPO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Permanently removes soft-deleted tenants after the configured retention period.
 */
@Component
public class TenantCleanupWorker {
    private final TenantCleanupMapper mapper;
    private final int batchSize;

    public TenantCleanupWorker(TenantCleanupMapper mapper,
                               @Value("${ravel.tenant.cleanup.batch-size:20}") int batchSize) {
        this.mapper = mapper;
        this.batchSize = Math.max(1, batchSize);
    }

    @Scheduled(cron = "${ravel.tenant.cleanup.cron:0 0 2 * * *}")
    @Transactional
    public void purgeExpiredTenants() {
        List<TenantPO> tenants = mapper.selectDueTenants(batchSize);
        for (TenantPO tenant : tenants) {
            purgeOne(tenant.getId());
        }
    }

    private void purgeOne(String tenantId) {
        mapper.deleteRolePermissions(tenantId);
        mapper.deleteUserRoles(tenantId);
        mapper.deleteRoleMenus(tenantId);
        mapper.purgeApiKeyGrants(tenantId);
        mapper.anonymizeApiKeys(tenantId);
        mapper.deleteOutboxEvents(tenantId);
        mapper.deleteInboxEvents(tenantId);
        mapper.deletePermissions(tenantId);
        mapper.deleteTenantPackage(tenantId);
        mapper.deleteQuotaUsage(tenantId);
        mapper.deleteUsers(tenantId);
        mapper.clearOrganizationParents(tenantId);
        mapper.deleteOrganizations(tenantId);
        mapper.deleteRoles(tenantId);
        mapper.clearMenuParents(tenantId);
        mapper.deleteMenus(tenantId);
        mapper.deleteSettings(tenantId);
        mapper.deleteTenant(tenantId);
    }
}
