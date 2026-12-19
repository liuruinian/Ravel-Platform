package com.ravel.system.infrastructure.apiroute.openapi;

import com.ravel.system.domain.apiroute.ApiRouteViolation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.net.*;
import java.util.*;
import java.util.stream.Collectors;

/** Match explicit HTTPS origins and all DNS answers. No wildcard domains, redirects, or metadata endpoints. */
@Component
public class UpstreamAllowlistValidator {
    @FunctionalInterface
    interface Resolver { InetAddress[] resolve(String host) throws UnknownHostException; }
    private final Set<String> documents;
    private final Set<String> upstreams;
    private final boolean development;
    private final Resolver resolver;

    @Autowired
    public UpstreamAllowlistValidator(OpenApiProperties properties) {
        this(properties.allowedDocuments(), properties.allowedUpstreams(), properties.allowPrivateDevelopment(), InetAddress::getAllByName);
    }

    UpstreamAllowlistValidator(List<String> documents, List<String> upstreams, boolean development, Resolver resolver) {
        this.documents = origins(documents);
        this.upstreams = origins(upstreams);
        this.development = development;
        this.resolver = resolver;
    }

    private static Set<String> origins(List<String> configured) {
        return configured.stream().filter(s -> !s.isBlank()).map(String::strip).map(URI::create).map(uri -> {
            if (!Set.of("", "/").contains(uri.getRawPath())) throw ApiRouteViolation.forbiddenAddress();
            return origin(uri);
        }).collect(Collectors.toUnmodifiableSet());
    }

    static String origin(URI uri) {
        if (uri == null || !"https".equals(uri.getScheme()) || uri.getHost() == null
                || uri.getPort() == 0 || uri.getPort() > 65535 || uri.getUserInfo() != null
                || uri.getRawQuery() != null || uri.getRawFragment() != null
                || uri.getRawAuthority().endsWith(":") || uri.getHost().endsWith(".")
                || uri.getRawPath().length() > 1024 || uri.getRawPath().contains("//")
                || !uri.getRawPath().matches("[a-zA-Z0-9_./~-]*")
                || Arrays.stream(uri.getRawPath().split("/")).anyMatch(s -> s.equals(".") || s.equals(".."))) {
            throw ApiRouteViolation.forbiddenAddress();
        }
        String host = uri.getHost().toLowerCase(Locale.ROOT);
        if (host.equals("metadata") || host.startsWith("metadata.") || host.equals("instance-data")
                || host.equals("instance-data.ec2.internal")) throw ApiRouteViolation.forbiddenAddress();
        return "https://" + host + (uri.getPort() == -1 || uri.getPort() == 443 ? "" : ":" + uri.getPort());
    }

    public InetAddress[] document(URI uri) { return resolve(uri, documents); }

    public String upstream(URI uri) {
        resolve(uri, upstreams);
        return origin(uri);
    }

    private InetAddress[] resolve(URI uri, Set<String> allowlist) {
        if (!allowlist.contains(origin(uri))) throw ApiRouteViolation.forbiddenAddress();
        try {
            InetAddress[] addresses = resolver.resolve(uri.getHost());
            if (addresses.length == 0) throw ApiRouteViolation.forbiddenAddress();
            for (var address : addresses) {
                if (!permitted(address)) throw ApiRouteViolation.forbiddenAddress();
            }
            return addresses.clone();
        } catch (UnknownHostException unavailable) {
            throw new ApiRouteViolation("OPENAPI_DNS_FAILED", "Cannot resolve an allowed host");
        }
    }

    private boolean permitted(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isMulticastAddress() || address.isLinkLocalAddress()) return false;
        byte[] bytes = address.getAddress();
        int first = Byte.toUnsignedInt(bytes[0]);
        int second = Byte.toUnsignedInt(bytes[1]);
        if (bytes.length == 4) {
            if (first == 0 || first >= 224 || (first == 100 && second >= 64 && second <= 127)
                    || (first == 198 && (second == 18 || second == 19))
                    || (first == 192 && second == 0 && bytes[2] == 0)) return false;
        } else {
            // Only global unicast. Never authorize the IPv6 metadata address, NAT64 or IPv4-compatible forms.
            if (address.getHostAddress().equalsIgnoreCase("fd00:ec2:0:0:0:0:0:254")) return false;
            if (address.isLoopbackAddress() || (first & 0xfe) == 0xfc) return development;
            if ((first & 0xe0) != 0x20 || first == 0x20 && second == 0x02) return false;
        }
        return development || !(address.isLoopbackAddress() || address.isSiteLocalAddress());
    }
}
