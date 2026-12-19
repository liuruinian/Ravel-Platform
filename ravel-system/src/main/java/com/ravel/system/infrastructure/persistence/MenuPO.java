package com.ravel.system.infrastructure.persistence;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("ravel_menu")
public class MenuPO {
    @TableId
    private Long id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("parent_id")
    private Long parentId;
    private String name;
    private String path;
    private String component;
    private String permission;
    @TableField("menu_type")
    private String menuType;
    private String icon;
    @TableField("sort_order")
    private Integer sortOrder;
    private Boolean visible;
    private String status;
    @TableField("created_at")
    private Instant createdAt;
    @TableField("updated_at")
    private Instant updatedAt;
    @TableField("deleted_at")
    private Instant deletedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long v) {
        id = v;
    }

    public String getTenantId() {
        return tenantId;
    }

    public void setTenantId(String v) {
        tenantId = v;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long v) {
        parentId = v;
    }

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String v) {
        path = v;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String v) {
        component = v;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String v) {
        permission = v;
    }

    public String getMenuType() {
        return menuType;
    }

    public void setMenuType(String v) {
        menuType = v;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String v) {
        icon = v;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer v) {
        sortOrder = v;
    }

    public Boolean getVisible() {
        return visible;
    }

    public void setVisible(Boolean v) {
        visible = v;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant v) {
        createdAt = v;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant v) {
        updatedAt = v;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant v) {
        deletedAt = v;
    }
}
