package com.ravel.system.application.rbac.query;

import com.ravel.system.infrastructure.persistence.UserPO;

public record UserView(Long id, String username, String displayName,
                       @FieldMaskRule(permission = "user.email.read", strategy = "MASK") String email,
                       @FieldMaskRule(permission = "user.phone.read", strategy = "PARTIAL", prefix = 3, suffix = 2) String phone,
                       String status, Long orgId) {
    public static UserView from(UserPO user) {
        return new UserView(user.getId(), user.getUsername(), user.getDisplayName(), user.getEmail(),
                user.getPhone(), user.getStatus(), user.getOrgId());
    }
}
