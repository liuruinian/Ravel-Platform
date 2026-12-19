package com.ravel.system.infrastructure.apiroute.openapi;

import com.ravel.system.domain.apiroute.ApiRouteViolation;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.InputStreamEntity;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import static org.assertj.core.api.Assertions.*;

class OpenApiDocumentResponseTest {
    private final HttpGet request = new HttpGet("https://docs.example.org/openapi.json");
    private final BasicClassicHttpResponse response = new BasicClassicHttpResponse(200);

    @Test void cancelsOversizedChunkedTransportBeforeAnHttpClientCanDrainTheRemainder() {
        var input = new ByteArrayInputStream(new byte[OpenApiRouteParser.MAX_BYTES + 1025]);
        response.setEntity(new InputStreamEntity(input, ContentType.APPLICATION_JSON));
        assertThatThrownBy(() -> new OpenApiDocumentResponse(request).handleResponse(response))
                .isInstanceOf(ApiRouteViolation.class);
        assertThat(input.available()).isEqualTo(1024);
        assertThat(request.isCancelled()).isTrue();
    }

    @Test void cancelsOversizedAndRedirectResponsesBeforeReadingAnything() {
        for (int code : new int[] {200, 301, 307, 401, 500}) {
            var next = new HttpGet("https://docs.example.org/openapi.json");
            var input = new ByteArrayInputStream(new byte[64]);
            response.setCode(code);
            long size = code == 200 ? OpenApiRouteParser.MAX_BYTES + 1 : 64;
            response.setEntity(new InputStreamEntity(input, size, ContentType.APPLICATION_JSON));
            assertThatThrownBy(() -> new OpenApiDocumentResponse(next).handleResponse(response))
                    .isInstanceOfAny(ApiRouteViolation.class, IOException.class);
            assertThat(input.available()).isEqualTo(64);
            assertThat(next.isCancelled()).isTrue();
        }
    }

    @Test void preservesTheExactBytesOfValidDocuments() throws IOException {
        byte[] data = {35, 13, 10, 32};
        response.setEntity(new InputStreamEntity(new ByteArrayInputStream(data), ContentType.TEXT_PLAIN));
        assertThat(new OpenApiDocumentResponse(request).handleResponse(response)).containsExactly(data);
        assertThat(request.isCancelled()).isFalse();
    }
}
