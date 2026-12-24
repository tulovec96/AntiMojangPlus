package com.antimojangplus.network;

import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.utilities.InputValidator;

/**
 * Validates untrusted network input and applies configurable rate limits.
 * Works with the per-connection inbound packet path and with channel identifiers.
 */
public final class NetworkGuard {

    private static volatile RateLimiter inboundLimiter;
    private static volatile int configuredLimit = -1;

    private NetworkGuard() {}

    /** Returns true when an inbound packet may be processed. */
    public static boolean allowInboundPacket(String packetName) {
        SecurityManager manager = SecurityManager.getInstance();
        if (!manager.isModuleEnabled(SecurityModule.PACKET_RATE_LIMIT)) return true;

        SecurityConfig config;
        try {
            config = SecurityConfig.getInstance();
        } catch (Throwable ignored) {
            return true;
        }
        if (!config.isPacketRateLimitEnabled()) return true;

        int limit = config.getMaxPacketsPerSecond();
        RateLimiter limiter = inboundLimiter;
        if (limiter == null || configuredLimit != limit) {
            synchronized (NetworkGuard.class) {
                if (inboundLimiter == null || configuredLimit != limit) {
                    inboundLimiter = new RateLimiter(limit, limit, 256);
                    configuredLimit = limit;
                }
                limiter = inboundLimiter;
            }
        }
        String key = packetName == null ? "unknown" : packetName;
        if (limiter.tryAcquire(key)) return true;

        manager.reportViolation(SecurityModule.PACKET_RATE_LIMIT, key, "inbound packet rate limit exceeded");
        return false;
    }

    /** Validate a channel identifier; invalid identifiers are rejected. */
    public static boolean isValidChannel(String namespace, String path) {
        if (!SecurityManager.getInstance().isModuleEnabled(SecurityModule.CHANNEL_VALIDATION)) return true;
        boolean valid = InputValidator.isValidIdentifier(namespace, path);
        if (!valid) {
            SecurityManager.getInstance().reportViolation(SecurityModule.CHANNEL_VALIDATION,
                    namespace + ":" + path, "malformed channel identifier");
        }
        return valid;
    }

    public static void reset() {
        synchronized (NetworkGuard.class) {
            if (inboundLimiter != null) inboundLimiter.reset();
        }
    }
}
