package com.ravel.system.application.apiroute.port;

import com.ravel.system.domain.apiroute.OpenApiSource;

public interface OpenApiDocumentClient {
    void validate(OpenApiSource source);
    byte[] fetch(OpenApiSource source);
}
