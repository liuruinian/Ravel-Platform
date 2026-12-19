package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.OwnershipDecision;
import com.ravel.system.domain.apikey.model.UserBinding;

public interface ApiKeyOwnershipPolicy {
    OwnershipDecision evaluate(String tenantId, UserBinding requested);
}
