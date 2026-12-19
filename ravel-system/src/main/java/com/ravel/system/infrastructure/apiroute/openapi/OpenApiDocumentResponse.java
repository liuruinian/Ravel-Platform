package com.ravel.system.infrastructure.apiroute.openapi;

import com.ravel.system.domain.apiroute.ApiRouteViolation;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;

import java.io.IOException;

/** Abort rejected responses before HttpClient drains the rest of a chunked document. */
final class OpenApiDocumentResponse implements HttpClientResponseHandler<byte[]> {
    private final HttpGet request;

    OpenApiDocumentResponse(HttpGet request) {
        this.request = request;
    }

    @Override public byte[] handleResponse(ClassicHttpResponse response) throws IOException {
        try {
            var entity = response.getEntity();
            if (response.getCode() != 200 || entity == null) throw new IOException("Document unavailable");
            if (entity.getContentLength() > OpenApiRouteParser.MAX_BYTES) throw ApiRouteViolation.invalid();
            byte[] bytes = entity.getContent().readNBytes(OpenApiRouteParser.MAX_BYTES + 1);
            if (bytes.length > OpenApiRouteParser.MAX_BYTES) throw ApiRouteViolation.invalid();
            return bytes;
        } catch (IOException | RuntimeException rejected) {
            request.cancel();
            throw rejected;
        }
    }
}
