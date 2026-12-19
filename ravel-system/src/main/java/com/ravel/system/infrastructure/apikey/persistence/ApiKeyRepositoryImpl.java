package com.ravel.system.infrastructure.apikey.persistence;

import com.ravel.system.domain.apikey.model.*;
import com.ravel.system.domain.apikey.port.ApiKeyRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
public class ApiKeyRepositoryImpl implements ApiKeyRepository {
    private final ApiKeyBindingMapper mapper;
    private final ApiKeyRouteGrantMapper grants;

    public ApiKeyRepositoryImpl(ApiKeyBindingMapper mapper, ApiKeyRouteGrantMapper grants) {
        this.mapper = mapper;
        this.grants = grants;
    }

    @Override public long nextId() { return mapper.nextId(); }

    @Override public ApiKeyBinding find(String tenantId, long id) {
        ApiKeyBindingPO row = mapper.findActive(tenantId, id);
        if (row == null) throw ApiKeyViolation.missing();
        var user = row.getUserId() == null ? null : UserBinding.of(row.getUserId(), row.getTenantId());
        boolean enabled = row.getStatus() == 1;
        var customer = CustomerIdentity.builder().customerCode(row.getCustomerCode()).customerName(row.getCustomerName())
                .customerType(row.getCustomerType()).contactPerson(row.getContactPerson()).contactPhone(row.getContactPhone())
                .contactEmail(row.getContactEmail()).region(row.getRegion()).remark(row.getRemark()).enabled(enabled).build();
        return ApiKeyBinding.reconstitute(new ApiKeyId(id), row.getTenantId(), customer, AppKey.of(row.getAppKey()),
                EncryptedApiSecret.of(row.getSecretKey()), user, enabled ? ApiKeyLifecycleStatus.ENABLED
                        : ApiKeyLifecycleStatus.DISABLED, row.getVersion());
    }

    @Override public void insert(ApiKeyBinding binding, String operator) {
        var row = toRow(binding, operator);
        row.setCreateBy(operator);
        try {
            if (mapper.insert(row) != 1) throw ApiKeyViolation.conflict();
        } catch (DuplicateKeyException duplicate) {
            throw new ApiKeyViolation("API_KEY_DUPLICATE", "Customer code or AppKey already exists");
        }
    }

    @Override public void save(ApiKeyBinding binding, long previousVersion, String operator) {
        try {
            if (mapper.updateVersioned(toRow(binding, operator), previousVersion) != 1) throw ApiKeyViolation.conflict();
            if (binding.status() == ApiKeyLifecycleStatus.DELETED) grants.revoke(binding.tenantId(), binding.id().value());
        } catch (DuplicateKeyException duplicate) {
            throw new ApiKeyViolation("API_KEY_DUPLICATE", "Customer code already exists");
        }
    }

    private ApiKeyBindingPO toRow(ApiKeyBinding binding, String operator) {
        ApiKeyBindingPO row = new ApiKeyBindingPO();
        row.setId(binding.id().value());
        row.setTenantId(binding.tenantId());
        row.setCustomerCode(binding.customer().customerCode());
        row.setCustomerName(binding.customer().customerName());
        row.setCustomerType(binding.customer().customerType());
        row.setContactPerson(binding.customer().contactPerson());
        row.setContactPhone(binding.customer().contactPhone());
        row.setContactEmail(binding.customer().contactEmail());
        row.setRegion(binding.customer().region());
        row.setRemark(binding.customer().remark());
        row.setAppKey(binding.appKey().value());
        row.setSecretKey(binding.secret().value());
        row.setUserId(binding.isBound() ? binding.userId() : null);
        row.setBindStatus(binding.isBound() ? 1 : 0);
        row.setStatus(binding.status() == ApiKeyLifecycleStatus.ENABLED ? 1 : 0);
        row.setDelFlag(binding.status() == ApiKeyLifecycleStatus.DELETED ? "1" : "0");
        row.setVersion(binding.version());
        row.setUpdateBy(operator);
        return row;
    }
}
