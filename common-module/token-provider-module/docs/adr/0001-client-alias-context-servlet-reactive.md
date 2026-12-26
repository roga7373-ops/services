# ADR 0001: Client alias context in servlet and reactive stacks

- Status: Accepted
- Date: 2026-12-26

## Context

Consumers annotate service methods with `@WithClient` to select which technical token client alias should be used for outbound calls. The previous implementation stored the alias in a single `ThreadLocal`-based `AuthContext`, which broke in two ways:

- Nested `@WithClient` calls overwrote the outer alias instead of restoring it.
- Reactive calls can resume on different threads, so a `ThreadLocal` alias is not reliably visible in WebClient filters; the alias could be lost or leak between requests.

The module also needs a stable way to identify a client. In 4.x, `@WithClient` was often written with a property placeholder pointing at `clientId`, conflating the configuration key with the Keycloak client identifier.

## Decision

1. **Canonical client alias.** The alias is the key under `token.provider.clients.<alias>`. `clientId` remains a separate field used for OAuth client credentials. `@WithClient("service-b")` is the primary form.
2. **Legacy alias fallback.** `@WithClient("${token.provider.clients.service-b.clientId}")` remains supported. `ClientAliasResolver` resolves placeholders through the `Environment`, matches exact aliases first, then matches unique `clientId` values, and fails fast with `TokenProviderException` for blank, unresolved, unknown, or ambiguous values.
3. **Servlet context uses a thread-local stack.** `AuthContext.open(alias)` pushes the alias and restores the previous one on close. Nested calls therefore see the inner alias inside the inner scope and the outer alias afterwards.
4. **Reactive context uses the Reactor Context.** `ReactiveAuthContextAspect` adapts `Mono`/`Flux` return values with `contextWrite(...)`. `AuthWebClientFilter` reads the alias using `Mono.deferContextual(...)`. No `ThreadLocal` is used on the reactive path.
5. **Auto-registered aspect.** `TokenProviderAspectAutoConfiguration` registers the servlet aspect for servlet applications and the reactive aspect for reactive applications, conditional on AOP classes. Consumers no longer declare aspect beans manually.
6. **Fail-fast resolution.** The alias is resolved when the annotated method is invoked, not lazily deep in a transport call, so configuration errors surface immediately with a clear error type.

## Alternatives considered

- **Single ThreadLocal for both stacks.** Rejected: Reactor operators may run on different threads; the alias can be missing or leak across requests.
- **Reactive context propagated only by the WebClient filter.** Rejected: the filter needs to know the alias; relying on request metadata or a thread-local is fragile and does not compose with nested calls.
- **Accept free-form `clientId` strings in `@WithClient`.** Rejected as the canonical form: it couples annotations to Keycloak identifiers and prevents aliasing/rotation. Kept only as a fail-fast legacy fallback.
- **Resolve alias eagerly at startup by scanning annotations.** Rejected: runtime resolution at invocation is simpler, handles property placeholders, and still fails fast per call.

## Consequences

- Nested servlet calls restore the previous alias correctly.
- Reactive call chains carry the alias through subscription context, independent of scheduler/thread.
- Configuration mistakes fail fast with `TokenProviderException`.
- `@WithClient` is subject to normal Spring AOP limits: self-invocation and non-proxied calls are not intercepted; in the servlet stack the alias does not cross manually started threads; in the reactive stack the annotated method must return `Mono` or `Flux`.
- Consumers must have AOP support available (for example `spring-boot-starter-aop`) for the aspect to be created.
