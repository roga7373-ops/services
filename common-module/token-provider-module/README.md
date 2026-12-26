# Token Provider Module

Shared Spring Boot starter for two concerns:

- **Inbound JWT validation** for servlet and reactive services using Keycloak-style tokens and `security.token.*` properties.
- **Outbound technical tokens** for service-to-service calls using `token.provider.*` properties, `@WithClient`, Feign, and WebClient.

Artifact: `com.mda.lesson:token-provider-module:5.0.0-SNAPSHOT`  
Root package: `com.mda.lesson.tokenprovider`  
Java: 21  
Target platform: Spring Boot 3.5.x, Spring Cloud 2025.0.x

The module is a library starter: it has no `Main` class, no `application.yml`, no component-scanned `@Component`/`@SpringBootApplication` classes, and no Spring Boot Gradle plugin. Everything is registered through Spring Boot auto-configuration.

## Installation

```kotlin
dependencies {
    implementation("com.mda.lesson:token-provider-module:5.0.0-SNAPSHOT")
}
```

The module brings Spring Security resource-server and JOSE dependencies transitively. Optional integrations are activated only when the consumer already has the matching classes:

- Servlet security + Feign: Spring Web MVC, Spring Security, Spring Cloud OpenFeign, AOP.
- Reactive security + WebClient: Spring WebFlux, Spring Security, Reactor, AOP.
- Micrometer metrics: `MeterRegistry` on the classpath and in the context.

No consumer bean declarations are required for the security chain, error handlers, `@WithClient` aspect, token clients, interceptors, or filters.

## Inbound JWT validation

Minimal servlet or reactive configuration:

```yaml
security:
  token:
    enabled: true
    public-paths:
      - /actuator/health
      - /v3/api-docs/**
    realms:
      realm1:
        issuer: https://keycloak.example.com/realms/my-realm/
        jwk-set-uri: https://keycloak.example.com/realms/my-realm/protocol/openid-connect/certs
        audience: account        # optional
        client-id: service-a     # optional; checked against azp
    role-mappings:
      - path: /admin/**
        role: ROLE_admin
      - path: /service/**
        role: ROLE_service
    role-claim-paths:
      - realm_access.roles
      - resource_access.*.roles
    role-prefix: ROLE_
    csrf-enabled: false
```

Behavior:

- When `security.token.enabled=true`, at least one realm is required. Missing/blank `issuer` or `jwk-set-uri`, duplicate issuers after normalization, and incomplete role mappings fail at startup with a clear message.
- When `security.token.enabled=false` (the default), `realms`, `public-paths`, and `role-mappings` may be omitted; collections default to empty and no security beans are created.
- Issuer matching is normalized by trimming whitespace and trailing `/` on both configured and token issuers. JWT parsing is delegated to Spring Security/Nimbus; issuer lookup uses `JwtIssuerAuthenticationManagerResolver` / `JwtIssuerReactiveAuthenticationManagerResolver`.
- Token lifetime is validated by Spring Security's `JwtTimestampValidator` with the configured `Clock` bean when present (`Clock.systemUTC()` otherwise).
- `audience` and `client-id`/`azp` are optional and checked only when configured.
- Roles are read from configurable claim paths with `*` matching one map segment. Defaults are `realm_access.roles` and `resource_access.*.roles`. Authorities are `role-prefix` + role. `role-mappings[].role` is a ready authority such as `ROLE_admin`.
- A default `SecurityFilterChain` / `SecurityWebFilterChain` is created only if the consumer has not defined one. It is stateless, disables CSRF unless `security.token.csrf-enabled=true`, applies `public-paths` with `permitAll()`, applies role mappings with `hasAuthority`, and requires authentication for everything else.
- Additional authorization rules can be supplied with `Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>` (servlet) or `Customizer<ServerHttpSecurity.AuthorizeExchangeSpec>` (reactive). Customizers run after module role rules and before `anyRequest().authenticated()`.
- A request to a public path without `Authorization` succeeds. A request to a public path with an invalid `Authorization` header gets `401`.

### Error contract

401 and 403 responses use a JSON body compatible with `error-module` (the module has its own DTO and does not depend on `error-module`):

```json
{
  "timestamp": "2026-01-01 12:00:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Unauthorized",
  "path": "/secured",
  "fieldErrors": []
}
```

401 responses include `WWW-Authenticate: Bearer error="invalid_token"`. Internal exception details are not included in the response; minimal diagnostics are written to the server log at debug level.

## Outbound technical tokens

```yaml
token:
  provider:
    url-token-service: https://token-service.example.com
    connect-timeout-ms: 2000
    read-timeout-ms: 5000
    max-retries: 2
    retry-backoff-ms: 200
    clients:
      service-b:
        client-id: service-b
        client-secret: ${SERVICE_B_CLIENT_SECRET}
```

Both `url-token-service` and legacy camelCase `urlTokenService` are accepted. The URL must be an absolute `http(s)` URL without user info; the token endpoint path `/v1/keycloak/tech/token` is appended with `UriComponentsBuilder`.

Use the canonical map key (`service-b`) as the client alias:

```java
@Service
@RequiredArgsConstructor
public class ExternalApiService {
    private final ServiceFeignClient client;

    @WithClient("service-b")
    public String call() {
        return client.getHello();
    }
}
```

Legacy `@WithClient("${token.provider.clients.service-b.clientId}")` is still resolved as a fallback: the resolved value is matched against configured aliases first, then against unique `clientId` values. Blank, unresolved, unknown, or ambiguous aliases fail fast with `TokenProviderException`.

### Contracts and transports

- Sync: `TechnicalTokenProvider#getToken(alias)`, `#invalidate(alias)`.
- Reactive: `ReactiveTechnicalTokenProvider#getToken(alias)`, `#invalidate(alias)`.
- Servlet + OpenFeign: auto-registers the internal `FeignTokenClient`, `AuthFeignInterceptor`, and `FeignTokenRetryCapability`. Consumers must not add `FeignTokenClient` to their own `@EnableFeignClients`.
- Reactive WebClient: auto-registers a `WebClientCustomizer` that adds `AuthWebClientFilter` to the auto-configured `WebClient.Builder`. The token client uses its own internal `WebClient` without that filter, so token loading cannot recurse.
- `AuthFeignInterceptor` and `AuthWebClientFilter` do nothing when no alias is active. They never overwrite an existing `Authorization` header.
- On downstream `401` for a request whose `Authorization` was added by the module, the cache entry is invalidated and the request is retried once with a new token. Requests carrying a caller-supplied `Authorization` are returned as-is without retrying or replacing that header.
- If an outbound alias is used without a configured `url-token-service`, alias resolution fails with `TokenProviderException` before the outbound call is attempted.
- If the token service is unavailable, or returns an empty/invalid response, the call fails with `TokenProviderException`; there is no anonymous fallback.

### Caching, retry, timeouts

- Cache TTL is `expiresIn - min(60s, expiresIn / 2)`. A token is not returned after that TTL.
- Sync caching uses a Caffeine `Cache`; reactive caching uses Caffeine `AsyncLoadingCache`. Both provide single-flight loading per alias for concurrent callers.
- Token-service responses are validated: non-blank `access_token`, positive `expires_in`, `token_type` equal to `Bearer` (case-insensitive). Invalid responses raise `TokenProviderException`.
- Only network/timeout errors and HTTP 5xx are retried, up to `max-retries` times (default 2) with exponential backoff and jitter. HTTP 4xx is never retried.
- Default connect timeout is 2s, read timeout is 5s; both are configurable.
- Secrets and tokens are never logged by module code.

### Context propagation: `@WithClient`

- Servlet: the alias is stored in a thread-local stack. Nested `@WithClient` calls restore the previous alias.
- Reactive: the aspect writes the alias into the Reactor Context with `contextWrite` for `Mono`/`Flux` return values. `AuthWebClientFilter` reads it with `deferContextual`. No ThreadLocal is used in the reactive path.
- The aspect is registered by `TokenProviderAspectAutoConfiguration` when AOP classes are present. Consumer services must not declare it manually.

Limitations:

- `@WithClient` only works on Spring-proxied bean methods. Self-invocation (`this.method()`) and calls on non-Spring objects are not intercepted.
- In the servlet stack, the alias does not cross threads started by the annotated method. In the reactive stack, the annotated method must return `Mono` or `Flux`; fire-and-forget subscriptions created inside the method are not covered unless they inherit the Reactor Context.
- An alias must be resolvable in `token.provider.clients`; it is resolved at invocation time so configuration mistakes fail fast.

## Observability

The module registers `TokenProviderMetrics` through an `ObjectProvider<MeterRegistry>`: when a `MeterRegistry` bean is present it records the following meters, otherwise it uses a no-op implementation:

- `token.provider.cache.hits` (counter, tag `client`)
- `token.provider.cache.misses` (counter, tag `client`)
- `token.provider.fetch` (timer, tag `client`)
- `token.provider.fetch.errors` (counter, tag `client`)

No `MeterRegistry` dependency is required at runtime.

## Customization

All auto-configured beans use `@ConditionalOnMissingBean` where an override makes sense, without `@Primary`:

- Provide your own `SecurityFilterChain` / `SecurityWebFilterChain` to replace the default chain.
- Override error handlers, `JwtAuthenticationConverter`, resolvers, `TechnicalTokenProvider`, `ReactiveTechnicalTokenProvider`, `AuthFeignInterceptor`, `AuthWebClientFilter`, or `TokenProviderMetrics` as needed.
- Add authorization customizers as described above.

## Build and publish

```powershell
cd common-module/token-provider-module
.\gradlew.bat test
.\gradlew.bat build
.\gradlew.bat publishToMavenLocal
```

Publishing to Nexus uses environment variables or Gradle properties (`-PnexusUsername=...`, `-PnexusPassword=...`), and `-PnexusUrl=...` with a default HTTPS URL. No credentials or secrets are hardcoded or printed by the build.

## Migration notes from 4.x

- Package moved from `com.mda.lesson.*` to `com.mda.lesson.tokenprovider.*`.
- Update `@WithClient` to the alias key, for example `@WithClient("service-b")`.
- Remove consumer declarations of `AuthContextAspect`, `FeignTokenClient` from `@EnableFeignClients`, and manual `TokenValidationProperties` scanning.
- `security.token.enabled=false` no longer requires `realms`.
- Legacy `${...clientId}` placeholders remain supported as a fallback.

## Further documentation

- [GLOSSARY.md](GLOSSARY.md)
- [ADR 0001: Client alias context in servlet and reactive stacks](docs/adr/0001-client-alias-context-servlet-reactive.md)
- [ADR 0002: Technical token cache and contract](docs/adr/0002-technical-token-cache-and-contract.md)
- [Refactor specification](docs/specs/token-provider-refactor.md)
