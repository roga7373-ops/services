package com.mda.lesson.tokenprovider.technical;

public interface TechnicalTokenProvider {

    String getToken(String clientAlias);

    default void invalidate(String clientAlias) {
    }
}
