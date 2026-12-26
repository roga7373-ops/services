package com.mda.lesson.tokenprovider.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Binds a technical token client alias to the annotated method invocation.
 *
 * <p>The value is either a canonical client alias (a key under
 * {@code token.provider.clients}) or, for compatibility, a property placeholder
 * that resolves to a configured client alias or clientId.</p>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface WithClient {
    String value();
}
