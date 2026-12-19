package com.ravel.apisix.client;

import com.ravel.apisix.config.ApisixProperties;
import com.ravel.apisix.model.ApisixConsumer;
import com.ravel.apisix.model.ApisixRoute;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.web.reactive.function.client.WebClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Explicit opt-in. Every resource has a new random name and is removed even if an assertion fails. */
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_APISIX_SMOKE", matches = "true")
class ApisixLiveSmokeTest {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final String name = "ravel-smoke-" + UUID.randomUUID().toString().replace("-", "");
    private final String base = System.getenv("APISIX_GATEWAY_URL");

    @Test void verifiesRealHmacAclRotationAndRevocation() throws Exception {
        var target = new ApisixProperties.Target();
        target.setAdminUrl(System.getenv("APISIX_ADMIN_URL"));
        target.setAdminApiKey(System.getenv("APISIX_ADMIN_KEY"));
        target.setCode("smoke");
        var admin = new WebClientApisixAdminClient(target, WebClient.builder());
        var upstream = URI.create(System.getenv("APISIX_SMOKE_UPSTREAM"));
        String route = name + "-get";
        String path = "/" + name + "/orders/42";
        String first = secret();
        String next = secret();
        try {
            admin.upsertRoute(ApisixRoute.secured(route, "GET", "/" + name + "/orders/{id}", upstream));
            admin.upsertConsumer(ApisixConsumer.hmac(name, "smoke", first, List.of()));
            expectStatus(path, first, 403);
            var grants = new ArrayList<>(IntStream.range(0, 499).mapToObj(i -> "aaa-filler-" + i).toList());
            grants.add(route);
            admin.upsertConsumer(ApisixConsumer.hmac(name, "smoke", first, grants));
            expectStatus(path, first, 200);
            expectStatus(path + "/extra", first, 404);
            admin.upsertConsumer(ApisixConsumer.hmac(name, "smoke", next, List.of(route)));
            expectStatus(path, next, 200);
            expectStatus(path, first, 401);
            admin.deleteConsumer(name, "smoke");
            expectStatus(path, next, 401);
        } finally {
            try { admin.deleteConsumer(name, "smoke"); }
            finally { admin.deleteRoute(route); }
        }
        expectStatus(path, next, 404);
    }

    private static String secret() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void expectStatus(String path, String secret, int expected) throws Exception {
        long end = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        int actual;
        int consecutive = 0;
        do {
            String date = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US)
                    .format(ZonedDateTime.now(ZoneOffset.UTC));
            String signing = name + "\nGET " + path + "\ndate: " + date + "\n";
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String signature = Base64.getEncoder().encodeToString(mac.doFinal(signing.getBytes(StandardCharsets.UTF_8)));
            String auth = "Signature keyId=\"" + name + "\",algorithm=\"hmac-sha256\",headers=\"@request-target date\",signature=\"" + signature + "\"";
            var request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(5))
                    .header("Date", date).header("Authorization", auth).GET().build();
            actual = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            consecutive = actual == expected ? consecutive + 1 : 0;
            if (consecutive == 3) return;
            Thread.sleep(250);
        } while (System.nanoTime() < end);
        assertThat(actual).as("APISIX data plane").isEqualTo(expected);
        assertThat(consecutive).isEqualTo(3);
    }
}
