package com.mda.lesson.tokenprovider.flux;

import com.mda.lesson.tokenprovider.annotation.WithClient;
import com.mda.lesson.tokenprovider.context.AuthContext;
import com.mda.lesson.tokenprovider.context.ClientAliasResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Aspect
@RequiredArgsConstructor
@Slf4j
public class ReactiveAuthContextAspect {

    private final ClientAliasResolver aliasResolver;

    @Around("@annotation(withClient)")
    public Object around(ProceedingJoinPoint pjp, WithClient withClient) throws Throwable {
        String alias = aliasResolver.resolveAlias(withClient.value());
        Object result = pjp.proceed();
        if (result instanceof Mono<?> mono) {
            log.debug("AuthContext bound to Mono for client alias: {}", alias);
            return mono.contextWrite(context -> context.put(AuthContext.REACTIVE_CLIENT_KEY, alias));
        }
        if (result instanceof Flux<?> flux) {
            log.debug("AuthContext bound to Flux for client alias: {}", alias);
            return flux.contextWrite(context -> context.put(AuthContext.REACTIVE_CLIENT_KEY, alias));
        }
        return result;
    }
}
