package com.antimojangplus.server_access;

import com.antimojangplus.utilities.InputValidator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Offline allowlist for the local client-side blocked-server check.
 *
 * <p>Derived from AnarchyMod's {@code Domains} class. All entries are local;
 * there is no remote fetch and no network I/O. A {@code *.example} entry also
 * matches the base domain. Custom entries are validated and capped before use.</p>
 */
public final class DomainAllowlist {

    public static final int MAX_CUSTOM_ENTRIES = 256;

    // Built-in exceptions. Includes 9b9t domains documented by the AnarchyMod README
    // (the original source shipped only the 6b6t/2b2t family in code - fixed here).
    private static final Set<String> BUILT_IN = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
        "*.9b9t.com", "*.9b9t.org",
        "*.2b2t.com",
        "*.6b6t.org", "*.10b10t.org", "*.6b6t.cc", "*.6b6t.me",
        "*.7b7t.me", "*.8b8t.org", "*.8b8t.xyz", "*.alacity.net",
        "*.anarchypvp.pw", "*.l2x9.org", "*.simpleanarchy.org"
    )));

    private static final Object LOCK = new Object();
    private static volatile Set<String> customDomains = Collections.emptySet();

    private DomainAllowlist() {}

    /** Decide whether the client blocked-server check should allow this host. */
    public static boolean allows(String input, boolean allowAll) {
        return allowAll || contains(input);
    }

    public static boolean contains(String input) {
        return firstMatch(input) != null;
    }

    /** Return the first matching allowlist pattern (built-in first), or null when none matches. */
    public static String firstMatch(String input) {
        String host = InputValidator.canonicalHost(input, false);
        if (host == null) return null;
        for (String entry : BUILT_IN) {
            if (matchesNormalized(host, entry)) return entry;
        }
        Set<String> snapshot = customDomains;
        for (String entry : snapshot) {
            if (matchesNormalized(host, entry)) return entry;
        }
        return null;
    }

    public static boolean matches(String input, String pattern) {
        String host = InputValidator.canonicalHost(input, false);
        String entry = canonicalPattern(pattern);
        return host != null && entry != null && matchesNormalized(host, entry);
    }

    private static boolean matchesNormalized(String host, String entry) {
        if (!entry.startsWith("*.")) return host.equals(entry);
        String base = entry.substring(2);
        return host.equals(base) || host.endsWith("." + base);
    }

    /** Canonicalize a domain or wildcard pattern, or return null if invalid. */
    public static String canonicalPattern(String input) {
        String canonical = InputValidator.canonicalHost(input, true);
        if (canonical == null) return null;
        String host = canonical.startsWith("*.") ? canonical.substring(2) : canonical;
        if (!host.contains(".")) return null;
        return canonical;
    }

    public static boolean isBuiltIn(String canonicalPattern) {
        return canonicalPattern != null && BUILT_IN.contains(canonicalPattern);
    }

    /** Atomically replace all custom entries. Built-ins are never altered. */
    public static void setCustomDomains(Collection<String> patterns) {
        Set<String> cleaned = new LinkedHashSet<>();
        if (patterns != null) {
            for (String raw : patterns) {
                if (cleaned.size() >= MAX_CUSTOM_ENTRIES) break;
                String value = canonicalPattern(raw);
                if (value != null && !BUILT_IN.contains(value)) cleaned.add(value);
            }
        }
        synchronized (LOCK) {
            customDomains = Collections.unmodifiableSet(cleaned);
        }
    }

    public static List<String> getCustomDomains() {
        List<String> list = new ArrayList<>(customDomains);
        Collections.sort(list);
        return list;
    }

    public static List<String> getBuiltInDomains() {
        return new ArrayList<>(BUILT_IN);
    }

    public static String normalizeForTest(String input) {
        return InputValidator.canonicalHost(input, true);
    }

    static String normalizeHost(String input) {
        String lower = input == null ? null : input.toLowerCase(Locale.ROOT);
        return InputValidator.canonicalHost(lower, false);
    }
}
