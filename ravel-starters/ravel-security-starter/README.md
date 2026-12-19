# Ravel Security Starter

`ravel-security-starter` provides a small servlet security baseline shared by Ravel services.

## What it does

- Binds the current tenant to `TenantContext` for the lifetime of a request.
- Resolves a tenant from the `tenant_id`, `tenantId`, or `tenant` JWT claim.
- Accepts `X-Tenant-Id` for login and service-to-service calls when a token claim is not available.
- Rejects a request when a supplied header disagrees with the authenticated token.
- Clears the tenant in a `finally` block to prevent thread-pool leakage.
- Creates a stateless JWT resource-server chain when the application has not supplied one.

The starter never contains a signing key. Supply a decoder configuration from an environment variable or a secret
manager.

## Configuration

```yaml
ravel:
  security:
    tenant-header: X-Tenant-Id
    jwt:
      # Use one of these options. issuer-uri is preferred for OIDC.
      issuer-uri: ${RAVEL_JWT_ISSUER_URI:}
      jwk-set-uri: ${RAVEL_JWT_JWK_SET_URI:}
      secret: ${RAVEL_JWT_SECRET:}
```

`secret` is interpreted as Base64 first, then as UTF-8 when it is not valid Base64. HMAC keys must contain at least 32
bytes. JWT values are not logged.

## Application override

Provide your own `SecurityFilterChain` when a service needs its own authorization rules. Provide a `JwtDecoder` bean
when keys are managed outside the starter. In either case the `TenantFilter` bean remains available and can be inserted
after `BearerTokenAuthenticationFilter`.

## Tenant access

```java
String tenantId = TenantContext.requireTenantId();
TenantContext.

withTenant(tenantId, () ->repository.

findAll());
```

Use `TenantContext.wrap(task)` when handing work to an executor. Clear or restore context in custom task decorators as
well.
