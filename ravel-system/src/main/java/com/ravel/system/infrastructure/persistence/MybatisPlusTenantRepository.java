package com.ravel.system.infrastructure.persistence;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.ravel.system.domain.tenant.*;
import com.ravel.system.infrastructure.persistence.mapper.TenantMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Adapter from the domain repository port to MyBatis-Plus.
 */
@Repository
@DS("master")
public class MybatisPlusTenantRepository implements TenantRepository {
    private final TenantMapper mapper;

    public MybatisPlusTenantRepository(TenantMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<Tenant> findById(TenantId id) {
        TenantPO po = mapper.selectById(id.value());
        return po == null ? Optional.empty() : Optional.of(toDomain(po));
    }

    @Override
    public List<Tenant> findAll() {
        return mapper.selectList(null).stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public void save(Tenant tenant) {
        TenantPO po = toPO(tenant);
        if (mapper.selectById(po.getId()) == null) {
            mapper.insert(po);
        } else {
            mapper.updateById(po);
        }
    }

    private Tenant toDomain(TenantPO po) {
        return Tenant.reconstitute(new TenantId(po.getId()), po.getName(),
                TenantStatus.valueOf(po.getStatus()),
                po.getIsolationMode() == null ? TenantIsolationMode.SHARED_SCHEMA
                        : TenantIsolationMode.valueOf(po.getIsolationMode()),
                po.getCreatedAt(), po.getDeletedAt(), po.getPurgeAfter());
    }

    private TenantPO toPO(Tenant tenant) {
        TenantPO po = new TenantPO();
        po.setId(tenant.id().value());
        po.setName(tenant.name());
        po.setStatus(tenant.status().name());
        po.setIsolationMode(tenant.isolationMode().name());
        po.setCreatedAt(tenant.createdAt());
        po.setDeletedAt(tenant.deletedAt());
        po.setPurgeAfter(tenant.purgeAfter());
        return po;
    }
}
