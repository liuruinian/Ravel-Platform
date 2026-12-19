package com.ravel.system.application.rbac.menu;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.infrastructure.persistence.MenuPO;
import com.ravel.system.infrastructure.persistence.mapper.MenuMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class MenuApplicationService {
    private final MenuMapper menus;

    public MenuApplicationService(MenuMapper menus) {
        this.menus = menus;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<MenuPO> listMenus() {
        return menus.selectList(new LambdaQueryWrapper<MenuPO>()
                .eq(MenuPO::getTenantId, tenantId())
                .isNull(MenuPO::getDeletedAt)
                .orderByAsc(MenuPO::getSortOrder));
    }

    @Transactional
    public MenuPO saveMenu(RbacApplicationService.MenuCommand command) {
        String tenant = tenantId();
        MenuPO menu = new MenuPO();
        menu.setTenantId(tenant);
        apply(menu, command, tenant);
        menu.setStatus("ACTIVE");
        menus.insert(menu);
        return menu;
    }

    @Transactional
    public MenuPO updateMenu(Long id, RbacApplicationService.MenuCommand command) {
        String tenant = tenantId();
        MenuPO menu = menus.selectOne(new LambdaQueryWrapper<MenuPO>()
                .eq(MenuPO::getTenantId, tenant)
                .eq(MenuPO::getId, id)
                .isNull(MenuPO::getDeletedAt));
        if (menu == null) {
            throw new RavelException("MENU_NOT_FOUND", "Menu not found");
        }
        if (id.equals(command.parentId())) {
            throw new RavelException("MENU_PARENT_CYCLE", "A menu cannot be its own parent");
        }
        apply(menu, command, tenant);
        menus.updateById(menu);
        return menu;
    }

    private void apply(MenuPO menu, RbacApplicationService.MenuCommand command, String tenant) {
        if (command.parentId() != null && menus.selectOne(new LambdaQueryWrapper<MenuPO>()
                .eq(MenuPO::getTenantId, tenant)
                .eq(MenuPO::getId, command.parentId())
                .eq(MenuPO::getStatus, "ACTIVE")
                .isNull(MenuPO::getDeletedAt)) == null) {
            throw new RavelException("PARENT_MENU_NOT_FOUND", "Parent menu does not belong to this tenant");
        }
        menu.setParentId(command.parentId());
        menu.setName(command.name());
        menu.setPath(command.path());
        menu.setComponent(command.component());
        menu.setPermission(command.permission());
        menu.setMenuType(command.menuType() == null ? "MENU" : command.menuType());
        menu.setIcon(command.icon());
        menu.setSortOrder(command.sortOrder() == null ? 0 : command.sortOrder());
        menu.setVisible(command.visible() == null || command.visible());
    }

    @Transactional
    public void deleteMenu(Long id) {
        MenuPO menu = menus.selectOne(new LambdaQueryWrapper<MenuPO>()
                .eq(MenuPO::getTenantId, tenantId())
                .eq(MenuPO::getId, id)
                .isNull(MenuPO::getDeletedAt));
        if (menu == null) {
            throw new RavelException("MENU_NOT_FOUND", "Menu not found");
        }
        menu.setStatus("DELETED");
        menu.setDeletedAt(Instant.now());
        menus.updateById(menu);
    }
}
