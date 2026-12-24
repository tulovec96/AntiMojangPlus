package com.antimojangplus.utilities;

import com.antimojangplus.core.policy.DnsAnswerCache;
import com.antimojangplus.core.policy.IpAddressPolicy;
import com.antimojangplus.core.policy.PolicyLimits;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;

/**
 * Local address detection and server address state.
 *
 * <p>Checks every resolved address (multi-homed and DNS rebinding safe) with a
 * full private/reserved range classifier, caches answers briefly, and checks
 * IP literals without DNS.</p>
 */
public class LocalAddressUtil {

    /** Current server address, set on connect, cleared on disconnect. */
    public static volatile String serverAddress = null;

    private static final DnsAnswerCache DNS_CACHE = new DnsAnswerCache(
            PolicyLimits.MAX_DNS_CACHE_ENTRIES, PolicyLimits.DNS_CACHE_TTL_MS, System::currentTimeMillis);

    /** True when the host text is an IP literal in a local/private/reserved range (no DNS). */
    public static boolean isLocalLiteral(String host) {
        return IpAddressPolicy.isLocalLiteral(stripBrackets(host));
    }

    private static String stripBrackets(String host) {
        if (host == null) return null;
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.startsWith("[") && h.endsWith("]")) h = h.substring(1, h.length() - 1);
        while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        return h;
    }

    /**
     * Checks if a hostname resolves to any local/private/reserved address.
     * Results are cached for a short TTL; failures are not cached.
     */
    public static boolean isLocalAddress(String host) throws UnknownHostException {
        if (host == null) return false;
        String value = stripBrackets(host);
        if (value == null || value.isEmpty()) return false;
        // Strip a trailing port if present (non-bracketed host:port).
        int colon = value.lastIndexOf(':');
        if (colon > 0 && value.indexOf(':') == colon && value.indexOf(']') < 0) {
            String maybePort = value.substring(colon + 1);
            if (!maybePort.isEmpty() && maybePort.chars().allMatch(c -> c >= '0' && c <= '9')) {
                value = value.substring(0, colon);
            }
        }
        if (IpAddressPolicy.isLocalLiteral(value)) return true;
        Boolean cached = DNS_CACHE.get(value);
        if (cached != null) return cached;

        boolean local = false;
        for (InetAddress address : InetAddress.getAllByName(value)) {
            if (IpAddressPolicy.isLocalOrReserved(address)) {
                local = true;
                break;
            }
        }
        DNS_CACHE.put(value, local);
        return local;
    }

    /** Non-throwing variant for guards that must fail open on DNS errors. */
    public static boolean isLocalAddressQuiet(String host) {
        try {
            return isLocalAddress(host);
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public static DnsAnswerCache getDnsCache() {
        return DNS_CACHE;
    }
}
