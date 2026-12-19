package com.ravel.auth.security;

import com.ravel.auth.persistence.UserAccountMapper;
import com.ravel.auth.persistence.UserAccountPO;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final UserAccountMapper userMapper;

    public DatabaseUserDetailsService(UserAccountMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String tenantId = TenantLoginContext.get();
        if (tenantId == null || tenantId.isBlank()) {
            throw new UsernameNotFoundException("Tenant context is required");
        }
        if (!"ACTIVE".equalsIgnoreCase(userMapper.findTenantStatus(tenantId))) {
            throw new UsernameNotFoundException("Tenant is suspended or unavailable");
        }
        Boolean subscriptionLoginAllowed = userMapper.isSubscriptionLoginAllowed(tenantId);
        if (Boolean.FALSE.equals(subscriptionLoginAllowed)) {
            throw new UsernameNotFoundException("Subscription is expired or unavailable");
        }
        UserAccountPO account = userMapper.findByTenantAndUsername(tenantId, username);
        if (account == null || account.getDeletedAt() != null || !"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new UsernameNotFoundException("User not found or disabled");
        }
        List<GrantedAuthority> authorities = new ArrayList<>();
        userMapper.findRoleCodes(tenantId, account.getId()).forEach(role ->
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        userMapper.findPermissions(tenantId, account.getId()).forEach(permission ->
                authorities.add(new SimpleGrantedAuthority("PERM_" + permission)));
        return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .authorities(authorities)
                .accountLocked(false)
                .disabled(false)
                .build();
    }
}
