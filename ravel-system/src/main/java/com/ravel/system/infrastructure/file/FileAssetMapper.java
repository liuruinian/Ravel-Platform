package com.ravel.system.infrastructure.file;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface FileAssetMapper extends BaseMapper<FileAssetPO> {
    @Select("SELECT * FROM ravel_file_asset WHERE tenant_id=#{tenantId} AND deleted_at IS NULL ORDER BY uploaded_at DESC")
    List<FileAssetPO> findActiveByTenant(@Param("tenantId") String tenantId);
}
