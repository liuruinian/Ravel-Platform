package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.ApiKeyBinding;
import com.ravel.system.domain.apikey.model.UserBinding;

public interface ApiKeyOwnershipPolicy {
    OwnershipDecisionResult evaluate(ApiKeyBinding binding, UserBinding userBinding);

    record OwnershipDecisionResult(boolean allowed, String reason) {
        public static OwnershipDecisionResult allow() { return new OwnershipDecisionResult(true, ""); }
        public static OwnershipDecisionResult deny(String reason) { return new OwnershipDecisionResult(false, reason); }
    }
}

