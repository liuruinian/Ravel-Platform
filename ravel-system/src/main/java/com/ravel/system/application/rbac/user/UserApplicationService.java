package com.ravel.system.application.rbac.user;

import com.ravel.system.application.apikey.port.ApiKeyLifecycle;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import com.ravel.system.application.rbac.RbacApplicationService;
import com.ravel.system.application.rbac.subscription.SubscriptionApplicationService;
import com.ravel.system.infrastructure.persistence.OrganizationPO;
import com.ravel.system.infrastructure.persistence.RolePO;
import com.ravel.system.infrastructure.persistence.UserPO;
import com.ravel.system.infrastructure.persistence.mapper.OrganizationMapper;
import com.ravel.system.infrastructure.persistence.mapper.RbacRelationMapper;
import com.ravel.system.infrastructure.persistence.mapper.RoleMapper;
import com.ravel.system.infrastructure.persistence.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class UserApplicationService {
    private final ApiKeyLifecycle apiKeys;
    private final UserMapper users;
    private final OrganizationMapper organizations;
    private final RoleMapper roles;
    private final RbacRelationMapper relations;
    private final PasswordEncoder passwordEncoder;
    private final SubscriptionApplicationService subscriptions;

    public UserApplicationService(UserMapper users, OrganizationMapper organizations, RoleMapper roles,
                                  RbacRelationMapper relations, PasswordEncoder passwordEncoder,
                                  SubscriptionApplicationService subscriptions, ApiKeyLifecycle apiKeys) {
        this.apiKeys = apiKeys;
        this.users = users;
        this.organizations = organizations;
        this.roles = roles;
        this.relations = relations;
        this.passwordEncoder = passwordEncoder;
        this.subscriptions = subscriptions;
    }

    private String tenantId() {
        return TenantContext.requireTenantId();
    }

    public List<UserPO> listUsers() {
        return users.selectList(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getTenantId, tenantId())
                .isNull(UserPO::getDeletedAt)
                .orderByDesc(UserPO::getId));
    }

    @Transactional
    public UserPO createUser(RbacApplicationService.UserCommand command) {
        String tenant = tenantId();
        subscriptions.assertUserCreationAllowed(tenant);
        if (users.selectOne(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getTenantId, tenant)
                .eq(UserPO::getUsername, command.username())) != null) {
            throw new RavelException("USER_ALREADY_EXISTS", "Username already exists in this tenant");
        }
        UserPO user = new UserPO();
        user.setTenantId(tenant);
        user.setUsername(command.username());
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setDisplayName(command.displayName());
        user.setEmail(command.email());
        user.setPhone(command.phone());
        user.setStatus(command.status() == null ? "ACTIVE" : command.status());
        if (command.orgId() != null) {
            findOrganization(command.orgId());
        }
        user.setOrgId(command.orgId());
        users.insert(user);
        return user;
    }

    @Transactional
    public UserPO updateUser(Long id, RbacApplicationService.UserCommand command) {
        UserPO user = findUser(id);
        if (command.displayName() != null) user.setDisplayName(command.displayName());
        if (command.email() != null) user.setEmail(command.email());
        if (command.phone() != null) user.setPhone(command.phone());
        if (command.status() != null) user.setStatus(command.status());
        if (command.orgId() != null) {
            findOrganization(command.orgId());
            user.setOrgId(command.orgId());
        }
        if (command.password() != null && !command.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(command.password()));
        }
        users.updateById(user);
        apiKeys.userChanged(user.getTenantId(), id);
        return user;
    }

    @Transactional
    public void deleteUser(Long id) {
        UserPO user = findUser(id);
        user.setStatus("DELETED");
        user.setDeletedAt(Instant.now());
        users.updateById(user);
        apiKeys.userChanged(user.getTenantId(), id);
    }

    @Transactional
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        UserPO user = findUser(userId);
        String tenant = tenantId();
        relations.deleteUserRoles(tenant, user.getId());
        for (Long roleId : roleIds == null ? List.<Long>of() : roleIds) {
            RolePO role = roles.selectOne(new LambdaQueryWrapper<RolePO>()
                    .eq(RolePO::getTenantId, tenant)
                    .eq(RolePO::getId, roleId)
                    .isNull(RolePO::getDeletedAt)
                    .eq(RolePO::getStatus, "ACTIVE"));
            if (role == null) {
                throw new RavelException("ROLE_NOT_FOUND", "Role does not belong to this tenant");
            }
            relations.insertUserRole(tenant, user.getId(), role.getId());
        }
    }

    public List<Long> listRoleIds(Long userId) {
        UserPO user = findUser(userId);
        return relations.findRoleIdsByUser(tenantId(), user.getId());
    }

    private UserPO findUser(Long id) {
        UserPO user = users.selectOne(new LambdaQueryWrapper<UserPO>()
                .eq(UserPO::getTenantId, tenantId())
                .eq(UserPO::getId, id)
                .isNull(UserPO::getDeletedAt));
        if (user == null) {
            throw new RavelException("USER_NOT_FOUND", "User not found");
        }
        return user;
    }

    private OrganizationPO findOrganization(Long id) {
        OrganizationPO organization = organizations.selectOne(new LambdaQueryWrapper<OrganizationPO>()
                .eq(OrganizationPO::getTenantId, tenantId())
                .eq(OrganizationPO::getId, id)
                .isNull(OrganizationPO::getDeletedAt)
                .eq(OrganizationPO::getStatus, "ACTIVE"));
        if (organization == null) {
            throw new RavelException("ORG_NOT_FOUND", "Organization not found");
        }
        return organization;
    }
}
