package com.ravel.system.infrastructure.scheduler;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper public interface ScheduledJobMapper extends BaseMapper<ScheduledJobPO>{@Select("SELECT * FROM ravel_scheduled_job WHERE tenant_id=#{tenantId} ORDER BY name")List<ScheduledJobPO> findByTenant(@Param("tenantId")String tenantId);}
