package com.mda.lesson.aspect;

import com.mda.lesson.annotation.WithClient;
import com.mda.lesson.util.AuthContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Aspect
@Slf4j
@RequiredArgsConstructor
public class AuthContextAspect {

    private final Environment environment;

    @Around("@annotation(withClient)")
    public Object around(ProceedingJoinPoint pjp, WithClient withClient) throws Throwable {
        try {
            String value = withClient.value();
            String resolved = environment.resolvePlaceholders(value);
            AuthContext.setClient(resolved);
            log.debug("AuthContext: {}", AuthContext.getClient());
            return pjp.proceed();
        } finally {
            AuthContext.clear();
            log.debug("AuthContext clear: {}", AuthContext.getClient());
        }
    }
}
