package com.mda.lesson.tokenprovider.context;

import com.mda.lesson.tokenprovider.annotation.WithClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

@Aspect
@RequiredArgsConstructor
@Slf4j
public class AuthContextAspect {

    private final ClientAliasResolver aliasResolver;

    @Around("@annotation(withClient)")
    public Object around(ProceedingJoinPoint pjp, WithClient withClient) throws Throwable {
        String alias = aliasResolver.resolveAlias(withClient.value());
        try (AuthContext.Scope ignored = AuthContext.open(alias)) {
            log.debug("AuthContext opened for client alias: {}", alias);
            return pjp.proceed();
        }
    }
}
