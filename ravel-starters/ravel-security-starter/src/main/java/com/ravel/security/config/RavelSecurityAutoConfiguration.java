package com.ravel.security.config;

import com.ravel.security.context.TenantStateResolver;
import com.ravel.security.context.TenantTaskDecorator;
import com.ravel.security.filter.TenantFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;

@AutoConfiguration
@ConditionalOnClass({SecurityFilterChain.class, JwtDecoder.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(name = "ravel.security.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(RavelSecurityProperties.class)
public class RavelSecurityAutoConfiguration {

    private static void addClaimAuthorities(Collection<String> values, String prefix,
                                            Collection<GrantedAuthority> authorities) {
        if (values != null) {
            values.stream().filter(value -> value != null && !value.isBlank())
                    .map(value -> new SimpleGrantedAuthority(prefix + value))
                    .forEach(authorities::add);
        }
    }

    @Bean
    @ConditionalOnMissingBean
    public TenantFilter ravelTenantFilter(RavelSecurityProperties properties,
                                          ObjectProvider<TenantStateResolver> resolverProvider) {
        return new TenantFilter(properties, resolverProvider);
    }

    @Bean
    @ConditionalOnMissingBean(TenantTaskDecorator.class)
    public TenantTaskDecorator ravelTenantTaskDecorator() {
        return new TenantTaskDecorator();
    }

    @Bean
    @ConditionalOnMissingBean(PasswordEncoder.class)
    public PasswordEncoder ravelPasswordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    @ConditionalOnMissingBean(JwtAuthenticationConverter.class)
    public JwtAuthenticationConverter ravelJwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            addClaimAuthorities(jwt.getClaimAsStringList("roles"), "ROLE_", authorities);
            addClaimAuthorities(jwt.getClaimAsStringList("permissions"), "PERM_", authorities);
            return authorities;
        });
        return converter;
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder ravelJwtDecoder(RavelSecurityProperties properties) {
        RavelSecurityProperties.Jwt jwt = properties.getJwt();
        if (jwt.getIssuerUri() != null && !jwt.getIssuerUri().isBlank()) {
            return JwtDecoders.fromIssuerLocation(jwt.getIssuerUri());
        }
        if (jwt.getJwkSetUri() != null && !jwt.getJwkSetUri().isBlank()) {
            return NimbusJwtDecoder.withJwkSetUri(jwt.getJwkSetUri()).build();
        }
        String secret = jwt.getSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Set ravel.security.jwt.secret, issuer-uri, or jwk-set-uri");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ignored) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < jwt.getMinimumSecretLength()) {
            throw new IllegalStateException("ravel.security.jwt.secret must contain at least "
                    + jwt.getMinimumSecretLength() + " bytes");
        }
        SecretKeySpec key = new SecretKeySpec(keyBytes, "HmacSHA256");
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE)
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain ravelSecurityFilterChain(HttpSecurity http, TenantFilter tenantFilter,
                                                        RavelSecurityProperties properties,
                                                        JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        String[] permitAll = properties.getPermitAll().toArray(String[]::new);
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(permitAll).permitAll().anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
                .addFilterAfter(tenantFilter, BearerTokenAuthenticationFilter.class);
        return http.build();
    }
}
