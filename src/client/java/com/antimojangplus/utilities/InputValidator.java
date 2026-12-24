package com.antimojangplus.utilities;

import java.net.IDN;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Central validation for untrusted input (server packets, config files, hostnames).
 * Every method fails closed: invalid input returns false or null.
 */
public final class InputValidator {

    public static final int MAX_IDENTIFIER_NAMESPACE = 64;
    public static final int MAX_IDENTIFIER_PATH = 256;
    public static final int MAX_HOSTNAME_LENGTH = 253;
    public static final int MAX_JSON_BYTES = 65_536;
    public static final int MAX_DISPLAY_STRING = 512;

    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]{1,64}");
    private static final Pattern PATH = Pattern.compile("[a-z0-9/._-]{1,256}");
    private static final Pattern LABEL = Pattern.compile("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?");

    private InputValidator() {}

    /** Validate a resource identifier split into namespace and path. */
    public static boolean isValidIdentifier(String namespace, String path) {
        if (namespace == null || path == null) return false;
        if (namespace.length() > MAX_IDENTIFIER_NAMESPACE || path.length() > MAX_IDENTIFIER_PATH) return false;
        return NAMESPACE.matcher(namespace).matches() && PATH.matcher(path).matches()
                && !path.startsWith("/") && !path.contains("//") && !path.contains("..");
    }

    /** Validate a full "namespace:path" identifier. */
    public static boolean isValidIdentifier(String identifier) {
        if (identifier == null || identifier.length() > MAX_IDENTIFIER_NAMESPACE + MAX_IDENTIFIER_PATH + 1) return false;
        int colon = identifier.indexOf(':');
        if (colon <= 0 || colon == identifier.length() - 1) return false;
        if (identifier.indexOf(':', colon + 1) >= 0) return false;
        return isValidIdentifier(identifier.substring(0, colon), identifier.substring(colon + 1));
    }

    /** Alias used by channel-rate and local-rules checks (NET-06). */
    public static boolean isValidChannelId(String identifier) {
        return isValidIdentifier(identifier);
    }

    /** True when the string has no ASCII control characters and is within the limit. */
    public static boolean hasNoControlChars(String value, int maxLength) {
        return isSafeDisplayString(value, maxLength);
    }

    /**
     * Validate and canonicalize a hostname. Accepts an optional trailing port and
     * an optional leading "*." wildcard marker. Returns ASCII lowercase form or null.
     */
    public static String canonicalHost(String input, boolean allowWildcard) {
        if (input == null) return null;
        String host = input.trim();
        if (host.isEmpty()) return null;
        boolean wildcard = false;
        if (allowWildcard && host.startsWith("*.")) {
            wildcard = true;
            host = host.substring(2);
        }
        if (host.isEmpty()) return null;

        if (host.startsWith("[")) {
            int close = host.indexOf(']');
            if (close < 0 || !isValidPortSuffix(host.substring(close + 1))) return null;
            host = host.substring(1, close);
            if (host.indexOf(':') < 0) return null;
            if (com.antimojangplus.core.policy.IpAddressPolicy.parseV6(host) == null) return null;
            return wildcard ? null : host.toLowerCase(Locale.ROOT);
        }
        int firstColon = host.indexOf(':');
        int lastColon = host.lastIndexOf(':');
        if (firstColon >= 0 && firstColon == lastColon) {
            if (!isValidPortSuffix(host.substring(firstColon))) return null;
            host = host.substring(0, firstColon);
        } else if (firstColon >= 0) {
            return null; // multiple colons outside brackets is invalid
        }

        for (int i = 0; i < host.length(); i++) {
            char c = host.charAt(i);
            if (c <= 0x20 || c == 0x7f) return null;
        }
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (host.isEmpty() || host.length() > MAX_HOSTNAME_LENGTH) return null;

        String ascii;
        try {
            ascii = IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return null;
        }
        if (ascii.isEmpty() || ascii.length() > MAX_HOSTNAME_LENGTH) return null;
        String[] labels = ascii.split("\\.", -1);
        for (String label : labels) {
            if (label.isEmpty() || label.length() > 63 || !LABEL.matcher(label).matches()) return null;
        }
        return wildcard ? "*." + ascii : ascii;
    }

    private static boolean isValidPortSuffix(String suffix) {
        if (suffix.isEmpty()) return true;
        if (suffix.charAt(0) != ':' || suffix.length() == 1 || suffix.length() > 6) return false;
        try {
            int port = Integer.parseInt(suffix.substring(1));
            return port >= 1 && port <= 65_535;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** True when a string is non-null, within limit and has no ASCII control characters. */
    public static boolean isSafeDisplayString(String value, int maxLength) {
        if (value == null || value.length() > maxLength) return false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') return false;
            if (c == 0x7f) return false;
        }
        return true;
    }

    /** Truncate a string for safe display, never returning null. */
    public static String truncate(String value, int maxLength) {
        if (value == null) return "";
        if (maxLength <= 0) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, maxLength) + "...(" + value.length() + " chars)";
    }

    /** Cap a configured integer to a safe range, falling back to the default. */
    public static int clampInt(int value, int min, int max, int fallback) {
        if (min > max) return fallback;
        if (value < min || value > max) return fallback;
        return value;
    }
}
