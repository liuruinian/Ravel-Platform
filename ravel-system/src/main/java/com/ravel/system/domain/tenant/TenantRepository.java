package com.ravel.system.domain.tenant;

import java.util.List;
import java.util.Optional;

/**
 * Domain-side repository port. The domain does not depend on MyBatis-Plus.
 */
public interface TenantRepository {
    Optional<Tenant> findById(TenantId id);

    List<Tenant> findAll();

    void save(Tenant tenant);
}
