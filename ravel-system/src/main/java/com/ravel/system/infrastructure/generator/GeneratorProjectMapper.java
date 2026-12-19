package com.ravel.system.infrastructure.generator;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface GeneratorProjectMapper extends BaseMapper<GeneratorProjectPO> {
    @Select("SELECT * FROM ravel_generator_project WHERE tenant_id=#{tenantId} ORDER BY updated_at DESC")
    List<GeneratorProjectPO> findByTenant(@Param("tenantId") String tenantId);
}
