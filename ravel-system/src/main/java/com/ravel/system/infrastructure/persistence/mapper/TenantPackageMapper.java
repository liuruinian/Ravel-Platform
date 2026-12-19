package com.ravel.system.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ravel.system.infrastructure.persistence.TenantPackagePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TenantPackageMapper extends BaseMapper<TenantPackagePO> {
}
