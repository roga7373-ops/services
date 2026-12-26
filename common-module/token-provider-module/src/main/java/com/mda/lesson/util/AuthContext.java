package com.mda.lesson.util;


public class AuthContext {

    private static final ThreadLocal<String> CLIENT = new ThreadLocal<>();

    public static void setClient(String clientAlias) {
        CLIENT.set(clientAlias);
    }

    public static String getClient() {
        return CLIENT.get();
    }

    public static void clear() {
        CLIENT.remove();
    }
}