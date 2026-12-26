package com.mda.lesson.tokenprovider.util;

public final class IssuerUtils {

    private IssuerUtils() {
    }

    /**
     * Normalizes an issuer by trimming surrounding whitespace and removing
     * trailing slashes so configured and token issuers compare consistently.
     */
    public static String normalize(String issuer) {
        if (issuer == null) {
            return null;
        }
        String trimmed = issuer.trim();
        int end = trimmed.length();
        while (end > 0 && trimmed.charAt(end - 1) == '/') {
            end--;
        }
        return trimmed.substring(0, end);
    }
}
