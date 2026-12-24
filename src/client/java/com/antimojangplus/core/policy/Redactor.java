package com.antimojangplus.core.policy;

import java.util.regex.Pattern;

/**
 * Secret redaction for all log and diagnostic output (PRIV-04, TEST-06).
 * Patterns are defensive: a token passed by mistake is replaced before it is printed.
 */
public final class Redactor {
    private Redactor() {}

    private static final Pattern BEARER = Pattern.compile("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+");
    private static final Pattern TOKEN_FIELD = Pattern.compile(
            "(?i)(\"?(?:accessToken|refreshToken|sessionToken|token|authorization|password|secret|client_secret)\"?\\s*[:=]\\s*\"?)([^\"\\s,}&]+)");
    private static final Pattern QUERY_SECRET = Pattern.compile(
            "(?i)([?&](?:access_token|refresh_token|token|key|secret|password)=)[^&\\s]+");
    private static final Pattern URL_USERINFO = Pattern.compile("([a-zA-Z][a-zA-Z0-9+.-]*://)([^/\\s@]+)@");

    public static String redact(String message) {
        if (message == null) return "";
        String out = BEARER.matcher(message).replaceAll("$1[REDACTED]");
        out = TOKEN_FIELD.matcher(out).replaceAll("$1[REDACTED]");
        out = QUERY_SECRET.matcher(out).replaceAll("$1[REDACTED]");
        out = URL_USERINFO.matcher(out).replaceAll("$1[REDACTED]@");
        return InputSanitizer.truncate(out, PolicyLimits.LOG_LINE_MAX_LENGTH);
    }

    /** True when the input contains something that looks like a secret (used by tests and self-test). */
    public static boolean containsSecret(String message) {
        if (message == null) return false;
        return !redact(message).equals(message);
    }

    /** Mask a token for the UI; never reveals more than a fixed bullet string. */
    public static String maskToken(String token) {
        if (token == null || token.isEmpty()) return "(none)";
        return "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022";
    }
}
