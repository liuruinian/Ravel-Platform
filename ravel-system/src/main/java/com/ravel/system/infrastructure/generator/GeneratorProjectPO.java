package com.ravel.system.infrastructure.generator;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;

@TableName("ravel_generator_project")
public class GeneratorProjectPO {
    @TableId private String id; private String tenantId; private String name; private String description; private String databaseType; private String tableName; private String packageName; private Instant updatedAt; private String status;
    public String getId(){return id;} public void setId(String v){id=v;} public String getTenantId(){return tenantId;} public void setTenantId(String v){tenantId=v;} public String getName(){return name;} public void setName(String v){name=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getDatabaseType(){return databaseType;} public void setDatabaseType(String v){databaseType=v;} public String getTableName(){return tableName;} public void setTableName(String v){tableName=v;} public String getPackageName(){return packageName;} public void setPackageName(String v){packageName=v;} public Instant getUpdatedAt(){return updatedAt;} public void setUpdatedAt(Instant v){updatedAt=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;}
}
