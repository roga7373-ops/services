package com.mda.lesson.tokenprovider.context;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Holder for the current outbound client alias.
 *
 * <p>In servlet flows the alias is stored in a thread-local stack so nested
 * {@code @WithClient} calls restore the outer alias. In reactive flows the
 * alias is carried in the Reactor Context instead.</p>
 */
public final class AuthContext {

    public static final String REACTIVE_CLIENT_KEY = AuthContext.class.getName() + ".clientAlias";

    private static final ThreadLocal<Deque<String>> CLIENT_STACK = new ThreadLocal<>();

    private AuthContext() {
    }

    public static Scope open(String clientAlias) {
        Deque<String> stack = CLIENT_STACK.get();
        if (stack == null) {
            stack = new ArrayDeque<>();
            CLIENT_STACK.set(stack);
        }
        stack.push(clientAlias);
        return () -> {
            Deque<String> current = CLIENT_STACK.get();
            if (current == null || current.isEmpty()) {
                CLIENT_STACK.remove();
                return;
            }
            current.pop();
            if (current.isEmpty()) {
                CLIENT_STACK.remove();
            }
        };
    }

    public static String currentClient() {
        Deque<String> stack = CLIENT_STACK.get();
        return stack == null ? null : stack.peek();
    }

    public interface Scope extends AutoCloseable {
        @Override
        void close();
    }
}
