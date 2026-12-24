package com.antimojangplus.core.policy;

import java.util.Locale;
import java.util.Set;

/**
 * Resource-pack URL policy (SEC-03). Only plain web schemes are allowed by default;
 * file, ftp, jar, data and every other scheme is rejected.
 */
public final class UrlPolicy {
    private UrlPolicy() {}

    public static final Set<String> DEFAULT_SCHEMES = Set.of("http", "https");

    /** Extract a lowercase scheme from a URL string, or null when absent/malformed. */
    public static String scheme(String url) {
        if (url == null) return null;
        String value = url.trim();
        if (value.isEmpty() || value.length() > PolicyLimits.MAX_URL_LENGTH) return null;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c <= 0x20 || c == 0x7f) return null;
        }
        int colon = value.indexOf(':');
        if (colon <= 0) return null;
        String scheme = value.substring(0, colon).toLowerCase(Locale.ROOT);
        for (int i = 0; i < scheme.length(); i++) {
            char c = scheme.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (i > 0 && ((c >= '0' && c <= '9') || c == '+' || c == '-' || c == '.'));
            if (!ok) return null;
        }
        return scheme;
    }

    public static boolean isAllowedScheme(String url) {
        String scheme = scheme(url);
        return scheme != null && DEFAULT_SCHEMES.contains(scheme);
    }

    public static boolean isAllowedScheme(String scheme, Set<String> allowed) {
        if (scheme == null || allowed == null) return false;
        return allowed.contains(scheme.toLowerCase(Locale.ROOT));
    }
}
