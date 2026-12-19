package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.MenuPO;

public record MenuView(Long id, Long parentId, String name, String path, String component, String permission,
                       String menuType, String icon, Integer sortOrder, Boolean visible, String status) {
    public static MenuView from(MenuPO menu) {
        return new MenuView(menu.getId(), menu.getParentId(), menu.getName(), menu.getPath(), menu.getComponent(),
                menu.getPermission(), menu.getMenuType(), menu.getIcon(), menu.getSortOrder(), menu.getVisible(),
                menu.getStatus());
    }
}
