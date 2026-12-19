package com.ravel.system.infrastructure.apikey.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ApiKeyBindingMapper extends BaseMapper<ApiKeyBindingPO> {
    @Select("SELECT nextval('apisix_ak_custom_binds_id_seq')")
    long nextId();

    @Select("SELECT * FROM apisix_ak_custom_binds WHERE tenant_id=#{tenantId} AND id=#{id} AND del_flag='0'")
    ApiKeyBindingPO findActive(String tenantId, long id);

    // Explicit NULL is required for unbinding. BaseMapper's default update strategy skips nulls.
    @Update("""
            UPDATE apisix_ak_custom_binds
               SET customer_code=#{row.customerCode}, customer_name=#{row.customerName}, customer_type=#{row.customerType},
                   contact_person=#{row.contactPerson}, contact_phone=#{row.contactPhone}, contact_email=#{row.contactEmail},
                   region=#{row.region}, remark=#{row.remark}, secret_key=#{row.secretKey},
                   bind_by=CASE WHEN user_id IS DISTINCT FROM #{row.userId,jdbcType=BIGINT} THEN #{row.updateBy} ELSE bind_by END,
                   bind_time=CASE WHEN user_id IS DISTINCT FROM #{row.userId,jdbcType=BIGINT} AND #{row.bindStatus}=1
                                  THEN CURRENT_TIMESTAMP ELSE bind_time END,
                   unbind_time=CASE WHEN bind_status=1 AND #{row.bindStatus}=0 THEN CURRENT_TIMESTAMP ELSE unbind_time END,
                   user_id=#{row.userId,jdbcType=BIGINT}, bind_status=#{row.bindStatus}, status=#{row.status},
                   del_flag=#{row.delFlag}, version=#{row.version}, update_by=#{row.updateBy}, update_time=CURRENT_TIMESTAMP
             WHERE tenant_id=#{row.tenantId} AND id=#{row.id} AND del_flag='0' AND version=#{previousVersion}
            """)
    int updateVersioned(ApiKeyBindingPO row, long previousVersion);
}
