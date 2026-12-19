package com.ravel.system.infrastructure.apikey.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;

@TableName("apisix_ak_custom_binds")
public class ApiKeyBindingPO {
    @TableId private Long id;
    @TableField("customer_code") private String customerCode;
    @TableField("customer_name") private String customerName;
    @TableField("customer_type") private String customerType;
    @TableField("contact_person") private String contactPerson;
    @TableField("contact_phone") private String contactPhone;
    @TableField("contact_email") private String contactEmail;
    private String region;
    @TableField("app_key") private String appKey;
    @TableField("secret_key") private String secretKey;
    @TableField("user_id") private Long userId;
    @TableField("bind_status") private Integer bindStatus;
    @TableField("status") private Integer status;
    @TableField("tenant_id") private String tenantId;
    private String remark;
    @TableField("create_by") private String createBy;
    @TableField("create_time") private Instant createTime;
    @TableField("update_by") private String updateBy;
    @TableField("update_time") private Instant updateTime;
    @TableField("del_flag") private String delFlag;
    private Long version;
    public Long getId(){return id;} public void setId(Long v){id=v;}
    public String getCustomerCode(){return customerCode;} public void setCustomerCode(String v){customerCode=v;}
    public String getCustomerName(){return customerName;} public void setCustomerName(String v){customerName=v;}
    public String getCustomerType(){return customerType;} public void setCustomerType(String v){customerType=v;}
    public String getContactPerson(){return contactPerson;} public void setContactPerson(String v){contactPerson=v;}
    public String getContactPhone(){return contactPhone;} public void setContactPhone(String v){contactPhone=v;}
    public String getContactEmail(){return contactEmail;} public void setContactEmail(String v){contactEmail=v;}
    public String getRegion(){return region;} public void setRegion(String v){region=v;}
    public String getAppKey(){return appKey;} public void setAppKey(String v){appKey=v;}
    public String getSecretKey(){return secretKey;} public void setSecretKey(String v){secretKey=v;}
    public Long getUserId(){return userId;} public void setUserId(Long v){userId=v;}
    public Integer getBindStatus(){return bindStatus;} public void setBindStatus(Integer v){bindStatus=v;}
    public Integer getStatus(){return status;} public void setStatus(Integer v){status=v;}
    public String getTenantId(){return tenantId;} public void setTenantId(String v){tenantId=v;}
    public String getRemark(){return remark;} public void setRemark(String v){remark=v;}
    public String getCreateBy(){return createBy;} public void setCreateBy(String v){createBy=v;}
    public Instant getCreateTime(){return createTime;} public void setCreateTime(Instant v){createTime=v;}
    public String getUpdateBy(){return updateBy;} public void setUpdateBy(String v){updateBy=v;}
    public void setUpdateTime(Instant v){updateTime=v;} public Instant getUpdateTime(){return updateTime;}
    public String getDelFlag(){return delFlag;} public void setDelFlag(String v){delFlag=v;}
    public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
}
