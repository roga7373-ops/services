package com.mda.lesson.tokenprovider.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Resolves the application's ObjectMapper or creates a JSON-compatible fallback.
 */
public final class ObjectMapperSupport {

    private ObjectMapperSupport() {
    }

    public static ObjectMapper resolve(ObjectProvider<ObjectMapper> provider) {
        return provider.getIfAvailable(() -> new ObjectMapper().findAndRegisterModules());
    }
}
