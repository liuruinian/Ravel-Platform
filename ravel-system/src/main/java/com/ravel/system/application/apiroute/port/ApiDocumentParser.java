package com.ravel.system.application.apiroute.port;

import com.ravel.system.domain.apiroute.OpenApiSource;
import com.ravel.system.domain.apiroute.ParsedApiDocument;

public interface ApiDocumentParser {
    ParsedApiDocument parse(byte[] content, OpenApiSource source);
}
