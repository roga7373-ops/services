# ADR 0002: Technical token cache and contract

- Status: Accepted
- Date: 2026-12-26

## Context

The 4.x module had several reliability and security problems in outbound technical-token handling:

- Sync cache entries ignored `expiresIn` and could be served until a fixed 15-minute fallback expired.
- Reactive cache stored a cold `Mono`, causing token-service calls on nearly every outbound request.
- There was no consistent response validation, retry policy, timeout, or typed failure.
- The Feign interceptor could apply to the token-fetching Feign client itself, risking recursion.
- On downstream 401, an expired/revoked token was never refreshed and retried.
- Secrets and tokens could be exposed through logging/build configuration.

## Decision

### Contracts and transports

- Introduce `TechnicalTokenProvider` (sync) and `ReactiveTechnicalTokenProvider` (reactive) interfaces. Interceptors/filters and business code depend on the contracts, not concrete clients.
- Keep two adapters: Feign for servlet and WebClient for reactive. OpenFeign remains optional and is enabled only when Feign classes and a token-service URL are present.
- The module auto-registers its internal Feign token client, excludes it from the global interceptor by target type and recursion guard, and builds its WebClient token client separately without `AuthWebClientFilter`.
- Existing `Authorization` headers are never overwritten. A caller-supplied `Authorization` header also suppresses the module's downstream-401 retry, because the module did not supply that token.
- For requests whose `Authorization` was added by the module, both transports invalidate the alias cache and retry a downstream 401 once with a fresh token.

### Cache and validation

- Cache key is the canonical client alias.
- TTL is computed by shared `TokenResponseValidator` as `expiresIn - min(60s, expiresIn / 2)` and stored as an absolute `expiresAt`. The shared `TokenCacheExpiry` maps that timestamp to Caffeine expiry, and each cache lookup also checks `TokenHolder#isExpired(Clock)` so tests and clock changes behave deterministically.
- Sync uses Caffeine `Cache`; reactive uses Caffeine `AsyncLoadingCache`. Both coalesce concurrent loads per alias (single-flight), and failed reactive loads are evicted via `doOnError`.
- Token responses are validated: non-null response, non-blank `access_token`, positive `expires_in` (overflow-safe), and `token_type` equal to `Bearer` ignoring case.
- `Clock` is injectable; default is `Clock.systemUTC()`.

### Failure handling

- Token-service base URL is validated at startup and when resolving an outbound alias as an absolute `http(s)` URL without user info, and combined with the endpoint path through the shared `TokenServiceUri` URI builder for both Feign and WebClient. There is no fallback URL, and using an outbound alias without it fails closed.
- Connect timeout defaults to 2s and read timeout to 5s; both are configurable.
- Retry only network/timeout errors and HTTP 5xx, with `max-retries` (default 2) and exponential backoff plus jitter. HTTP 4xx is not retried.
- All failures surface as `TokenProviderException`; outbound calls fail closed with no anonymous fallback.
- Failures are mapped and logged without secret/token values.

### Observability

- `TokenProviderMetrics` is optional. When `MeterRegistry` is available, a Micrometer implementation records cache hits/misses, fetch latency, and fetch errors tagged by alias; otherwise a no-op implementation is used.

## Alternatives considered

- **Cache the `Mono` itself (cold) or use a fixed TTL.** Rejected: cold `Mono` re-fetches per subscription and fixed TTL can serve expired tokens or refetch unnecessarily.
- **Use one generic retry mechanism for all HTTP errors.** Rejected: retrying 4xx wastes time on invalid credentials and hides configuration errors.
- **Share the main WebClient/Feign interceptor for token retrieval.** Rejected: causes recursion and can leak an incoming/outgoing token to the token service.
- **Fail-open (anonymous fallback) when token service is down.** Rejected: security requirement is fail-closed with a typed error.
- **Require Micrometer at compile/runtime.** Rejected: metrics are optional infrastructure.

## Consequences

- Tokens are reused across requests until their computed TTL and refreshed automatically after TTL or downstream 401.
- Concurrent load bursts produce one token-service request per alias.
- Misconfigured credentials fail quickly; transient outages are retried within bounded time and then fail with `TokenProviderException`.
- Token loading is decoupled from the general outbound client filter/interceptor, eliminating recursion.
- Slight delay before retry is intentional; callers should handle `TokenProviderException`.
