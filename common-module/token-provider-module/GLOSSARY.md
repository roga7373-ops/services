# Glossary

Terms used by `token-provider-module` and its documentation.

## Inbound validation

**Inbound validation** — validation of JWT access tokens presented by callers of a service, configured by `security.token.*`. Implemented for both servlet and reactive stacks through a shared `JwtValidationFactory`.

**Realm** — a trusted issuer configuration under `security.token.realms.<name>` with `issuer`, `jwk-set-uri`, optional `audience`, and optional `client-id` (matched against the token's `azp` claim).

**Issuer normalization** — trimming whitespace and removing trailing `/` from both the configured issuer and the token issuer before lookup/comparison, so `.../realms/x` and `.../realms/x/` address the same realm.

**Public path** — an entry in `security.token.public-paths` permitted through `permitAll()` without authentication. A public path is still rejected with 401 if the caller sends an invalid `Authorization` header.

**Role mapping** — an entry in `security.token.role-mappings` with `path` and `role`; `role` is a ready-made authority (for example `ROLE_admin`) enforced with `hasAuthority`.

**Role claim path** — a dotted path to role data in JWT claims, configured by `security.token.role-claim-paths`. `*` matches one map segment, for example `resource_access.*.roles`.

**Role prefix** — string prepended to role values extracted from claims, configured by `security.token.role-prefix`; default `ROLE_`.

**Authority** — Spring Security `GrantedAuthority` string, produced as `rolePrefix + role` and compared with role mapping `role` values.

**Disabled inbound mode** — `security.token.enabled=false`. No security beans are created, no realms are required, and inbound collections default to empty.

## Outbound technical tokens

**Token service** — the internal service that issues technical tokens via `POST /v1/keycloak/tech/token`. Its base URL is configured by `token.provider.url-token-service` (or legacy `urlTokenService`).

**Client alias** — the canonical identifier for an outbound client: the key under `token.provider.clients.<alias>`, for example `service-b`. Used in `@WithClient("service-b")` and as the cache key.

**Client ID** — the OAuth/Keycloak `client-id` field inside a client alias configuration. It is sent to the token service and is separate from the alias, although the legacy `${...clientId}` placeholder in `@WithClient` is resolved to the alias as a fallback.

**Technical token** — a token obtained from the token service on behalf of a client alias and attached to outbound service-to-service calls.

**`@WithClient`** — method annotation that binds a client alias to the current invocation. In servlet flows it opens a thread-local stack scope; in reactive flows it writes the alias into the Reactor Context for the returned `Mono`/`Flux`.

**AuthContext** — holder for the current alias. Servlet uses a thread-local stack; reactive uses the Reactor Context key `AuthContext.REACTIVE_CLIENT_KEY`.

**`TechnicalTokenProvider`** — synchronous contract for obtaining and invalidating technical tokens by alias.

**`ReactiveTechnicalTokenProvider`** — reactive contract returning `Mono<String>` / `Mono<Void>` for obtaining and invalidating technical tokens by alias.

**Feign adapter** — servlet transport implementation backed by the auto-registered internal `FeignTokenClient`; includes `AuthFeignInterceptor` and `FeignTokenRetryCapability`.

**WebClient adapter** — reactive transport implementation backed by `WebClientTokenClient`; calls are decorated by `AuthWebClientFilter` registered as a `WebClientCustomizer`.

**Single-flight** — coalescing concurrent token loads for the same alias so only one request is made to the token service while others wait for the same result.

**TTL (time to live)** — cache lifetime computed as `expiresIn - min(60s, expiresIn / 2)`, leaving a safety margin before the real token expiry.

**Typed token error** — `TokenProviderException`, thrown for unknown/blank aliases, invalid token-service responses, exhausted retries, timeouts, and transport failures.

**Recursion guard** — `TokenRequestGuard`, a thread-local depth counter that prevents `AuthFeignInterceptor` and retry capability logic from acting during the module's own token-service call.

## Errors and extensibility

**Error contract** — JSON body for 401/403 responses with fields `timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`. 401 responses also carry `WWW-Authenticate`.

**Customizer** — consumer-provided Spring `Customizer` bean for adding authorization rules to the default security chain without replacing the chain itself.

**Optional metrics** — Micrometer counters/timer registered only when a `MeterRegistry` bean is available; otherwise a no-op implementation is used.
