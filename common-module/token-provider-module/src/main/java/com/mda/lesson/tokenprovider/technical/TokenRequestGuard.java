package com.mda.lesson.tokenprovider.technical;

public final class TokenRequestGuard {

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);

    private TokenRequestGuard() {
    }

    public static boolean isActive() {
        return DEPTH.get() > 0;
    }

    public static Scope enter() {
        DEPTH.set(DEPTH.get() + 1);
        return () -> {
            int next = DEPTH.get() - 1;
            if (next <= 0) {
                DEPTH.remove();
            } else {
                DEPTH.set(next);
            }
        };
    }

    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
