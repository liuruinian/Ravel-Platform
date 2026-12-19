package com.ravel.system.domain.apikey.model;

import java.util.Objects;

public record OwnershipDecision(boolean allowed, String reason) {
    public OwnershipDecision {
        Objects.requireNonNull(reason, "reason");
    }
    public static OwnershipDecision allow() { return new OwnershipDecision(true, ""); }
    public static OwnershipDecision deny(String reason) { return new OwnershipDecision(false, Objects.requireNonNull(reason)); }
}

