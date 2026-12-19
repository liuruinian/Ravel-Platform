package com.ravel.system.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ravel.system.infrastructure.persistence.TenantQuotaUsagePO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface TenantQuotaUsageMapper extends BaseMapper<TenantQuotaUsagePO> {
    @Select("SELECT * FROM ravel_tenant_quota_usage WHERE tenant_id = #{tenantId} AND quota_code = #{quotaCode}")
    TenantQuotaUsagePO find(@Param("tenantId") String tenantId, @Param("quotaCode") String quotaCode);

    @Select("SELECT * FROM ravel_tenant_quota_usage WHERE tenant_id = #{tenantId} ORDER BY quota_code")
    List<TenantQuotaUsagePO> findAll(@Param("tenantId") String tenantId);

    @Insert("INSERT INTO ravel_tenant_quota_usage (tenant_id, quota_code, used_amount, quota_limit, version, updated_at) "
            + "VALUES (#{tenantId}, #{quotaCode}, 0, #{quotaLimit}, 0, CURRENT_TIMESTAMP) "
            + "ON CONFLICT (tenant_id, quota_code) DO NOTHING")
    int ensure(@Param("tenantId") String tenantId, @Param("quotaCode") String quotaCode,
               @Param("quotaLimit") long quotaLimit);

    @Update("UPDATE ravel_tenant_quota_usage SET used_amount = used_amount + #{amount}, version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE tenant_id = #{tenantId} AND quota_code = #{quotaCode} AND version = #{version} "
            + "AND (quota_limit = 9223372036854775807 OR used_amount + #{amount} <= quota_limit)")
    int consume(@Param("tenantId") String tenantId, @Param("quotaCode") String quotaCode,
                @Param("amount") long amount, @Param("version") long version);

    @Update("UPDATE ravel_tenant_quota_usage SET used_amount = GREATEST(0, used_amount - #{amount}), version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE tenant_id = #{tenantId} AND quota_code = #{quotaCode} AND version = #{version}")
    int release(@Param("tenantId") String tenantId, @Param("quotaCode") String quotaCode,
                @Param("amount") long amount, @Param("version") long version);

    @Update("UPDATE ravel_tenant_quota_usage SET used_amount = #{usedAmount}, quota_limit = #{quotaLimit}, "
            + "version = version + 1, updated_at = CURRENT_TIMESTAMP "
            + "WHERE tenant_id = #{tenantId} AND quota_code = #{quotaCode}")
    int setUsage(@Param("tenantId") String tenantId, @Param("quotaCode") String quotaCode,
                 @Param("usedAmount") long usedAmount, @Param("quotaLimit") long quotaLimit);
}
