package com.mda.lesson.tokenprovider.technical;

@FunctionalInterface
public interface RetrySleeper {
    void sleep(long millis) throws InterruptedException;
}
