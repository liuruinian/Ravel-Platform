package com.ravel.system.domain.apiroute;

import java.util.List;

public record ParsedApiDocument(String checksum, List<OpenApiOperation> operations) {
    public void requireChecksum(String expected) {
        if (expected != null && !expected.equals(checksum)) {
            throw new ApiRouteViolation("OPENAPI_PREVIEW_CHANGED", "Document changed since preview, refresh before syncing");
        }
    }

    public ParsedApiDocument { operations = List.copyOf(operations); }
}
