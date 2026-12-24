package com.antimojangplus.network;

import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.config.SettingsSnapshot;
import com.antimojangplus.core.policy.AdaptiveLimiter;
import com.antimojangplus.core.policy.LocalRules;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.monitoring.SecurityLogger;
import com.antimojangplus.utilities.InputValidator;

/**
 * Validates untrusted network input and applies configurable rate limits:
 * per-packet-type limit, per-channel limit, adaptive per-key log escalation,
 * packet size cap and local declarative rules.
 */
public final class NetworkGuard {

    private static volatile RateLimiter inboundLimiter;
    private static volatile int configuredLimit = -1;
    private static volatile int configuredBurst = -1;

    private static volatile RateLimiter channelLimiter;
    private static volatile int configuredChannelLimit = -1;

    private static final Object ADAPTIVE_LOCK = new Object();
    private static volatile AdaptiveLimiter adaptiveLimiter;
    private static volatile int adaptiveThreshold = -1;

    private NetworkGuard() {}

    private static SettingsSnapshot snapshot() {
        try {
            return SecurityConfig.getInstance().getSnapshot();
        } catch (Throwable ignored) {
            return SettingsSnapshot.DEFAULTS;
        }
    }

    private static SecurityConfig configOrNull() {
        try {
            return SecurityConfig.getInstance();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static AdaptiveLimiter adaptive() {
        int threshold = PolicyLimits.ADAPTIVE_DROP_THRESHOLD_PER_SECOND;
        AdaptiveLimiter limiter = adaptiveLimiter;
        if (limiter == null || adaptiveThreshold != threshold) {
            synchronized (ADAPTIVE_LOCK) {
                if (adaptiveLimiter == null || adaptiveThreshold != threshold) {
                    adaptiveLimiter = new AdaptiveLimiter(threshold, PolicyLimits.ADAPTIVE_QUIET_RESET_MS, 256, System::currentTimeMillis);
                    adaptiveThreshold = threshold;
                }
                limiter = adaptiveLimiter;
            }
        }
        return limiter;
    }

    /** Returns true when an inbound packet may be handled. */
    public static boolean allowInboundPacket(String packetName) {
        SecurityManager manager = SecurityManager.getInstance();
        if (!manager.isModuleEnabled(SecurityModule.PACKET_RATE_LIMIT)
                && !manager.isModuleEnabled(SecurityModule.LOCAL_RULES)) {
            return true;
        }
        SecurityConfig config = configOrNull();
        if (config == null) return true;
        SettingsSnapshot snap = config.getSnapshot();
        String key = packetName == null ? "unknown" : packetName;
        manager.getMetrics().recordPacketSeen();

        if (key.length() > PolicyLimits.MAX_PACKET_NAME_LENGTH) {
            manager.reportBlock(SecurityModule.LOCAL_RULES, "packet-name-length", key,
                    "packet name longer than " + PolicyLimits.MAX_PACKET_NAME_LENGTH);
            manager.getMetrics().recordPacketDropped();
            return false;
        }

        LocalRules rules = snap.rulesEnabled ? config.getLocalRules() : LocalRules.empty();
        LocalRules.Decision decision = rules.evaluatePacket(key);
        if (decision == LocalRules.Decision.DENY) {
            manager.reportBlock(SecurityModule.LOCAL_RULES, "local-rules", key, "denied by local rules");
            manager.getMetrics().recordPacketDropped();
            return false;
        }
        if (decision == LocalRules.Decision.ALLOW) return true;

        if (!manager.isModuleEnabled(SecurityModule.PACKET_RATE_LIMIT) || !snap.packetRateLimitEnabled) {
            return true;
        }

        int limit = snap.maxPacketsPerSecond;
        int burst = Math.max(1, snap.packetBurstSize);
        RateLimiter limiter = inboundLimiter;
        if (limiter == null || configuredLimit != limit || configuredBurst != burst) {
            synchronized (NetworkGuard.class) {
                if (inboundLimiter == null || configuredLimit != limit || configuredBurst != burst) {
                    inboundLimiter = new RateLimiter(burst, limit, 256);
                    configuredLimit = limit;
                    configuredBurst = burst;
                }
                limiter = inboundLimiter;
            }
        }
        if (limiter.tryAcquire(key)) return true;

        manager.getMetrics().recordPacketDropped();
        AdaptiveLimiter adaptive = adaptive();
        AdaptiveLimiter.Level level = snap.adaptiveRateLimitEnabled
                ? adaptive.recordDrop("packet:" + key)
                : AdaptiveLimiter.Level.NORMAL;
        if (level == AdaptiveLimiter.Level.ELEVATED) {
            SecurityLogger.warn("PACKET_RATE_LIMIT",
                    "adaptive limiter: repeated drops for type " + key + " (other types stay allowed)");
        }
        manager.reportViolation(SecurityModule.PACKET_RATE_LIMIT, key,
                snap.adaptiveRateLimitEnabled ? "inbound packet rate limit exceeded (adaptive)" : "inbound packet rate limit exceeded");
        return false;
    }

    /**
     * Per-channel inbound check used while decoding custom payloads (NET-01, NET-05, SEC-14).
     * Returns false when the payload must be discarded.
     */
    public static boolean allowInboundChannel(String channelId) {
        if (channelId == null || channelId.isEmpty()) return true;
        SecurityManager manager = SecurityManager.getInstance();
        SecurityConfig config = configOrNull();
        if (config == null) return true;
        SettingsSnapshot snap = config.getSnapshot();

        if (channelId.length() > PolicyLimits.MAX_IDENTIFIER_LENGTH) {
            manager.reportBlock(SecurityModule.CHANNEL_VALIDATION, "channel-length", channelId, "channel id too long");
            manager.getMetrics().recordPacketDropped();
            return false;
        }

        LocalRules rules = snap.rulesEnabled ? config.getLocalRules() : LocalRules.empty();
        LocalRules.Decision decision = rules.evaluateChannel(channelId);
        if (decision == LocalRules.Decision.DENY) {
            manager.reportBlock(SecurityModule.LOCAL_RULES, "local-rules", channelId, "denied by local rules");
            manager.getMetrics().recordPacketDropped();
            return false;
        }
        if (decision == LocalRules.Decision.ALLOW) return true;

        if (config.isChannelDeniedByProfile(channelId)) {
            manager.reportBlock(SecurityModule.CHANNEL_VALIDATION, "profile-deny", channelId, "denied by server profile");
            manager.getMetrics().recordPacketDropped();
            return false;
        }

        if (manager.isModuleEnabled(SecurityModule.CHANNEL_RATE_LIMIT)
                && snap.channelRateLimitEnabled && snap.packetRateLimitEnabled) {
            int channelLimit = snap.maxPacketsPerChannel;
            RateLimiter limiter = channelLimiter;
            if (limiter == null || configuredChannelLimit != channelLimit) {
                synchronized (NetworkGuard.class) {
                    if (channelLimiter == null || configuredChannelLimit != channelLimit) {
                        channelLimiter = new RateLimiter(channelLimit, channelLimit, 256);
                        configuredChannelLimit = channelLimit;
                    }
                    limiter = channelLimiter;
                }
            }
            if (!limiter.tryAcquire(channelId)) {
                manager.getMetrics().recordPacketDropped();
                AdaptiveLimiter adaptive = adaptive();
                AdaptiveLimiter.Level level = snap.adaptiveRateLimitEnabled
                        ? adaptive.recordDrop("channel:" + channelId)
                        : AdaptiveLimiter.Level.NORMAL;
                if (level == AdaptiveLimiter.Level.ELEVATED) {
                    SecurityLogger.warn("CHANNEL_RATE_LIMIT",
                            "adaptive limiter: repeated drops for channel " + channelId);
                }
                manager.reportViolation(SecurityModule.CHANNEL_RATE_LIMIT, channelId,
                        "per-channel packet rate limit exceeded");
                return false;
            }
        }
        return true;
    }

    /** App-level inbound packet size check (SEC-01). Returns false when over the configured cap. */
    public static boolean allowInboundBytes(int bytes, String packetName) {
        if (bytes < 0) return false;
        SecurityManager manager = SecurityManager.getInstance();
        if (!manager.isModuleEnabled(SecurityModule.PACKET_SIZE_LIMIT)) return true;
        int max = snapshot().maxPacketBytes;
        if (bytes <= max) return true;
        String subject = packetName == null ? "unknown" : packetName;
        manager.reportBlock(SecurityModule.PACKET_SIZE_LIMIT, "max-bytes", subject,
                "packet size " + bytes + " exceeds limit " + max);
        manager.getMetrics().recordPacketDropped();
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
            if (channelLimiter != null) channelLimiter.reset();
        }
        AdaptiveLimiter adaptive = adaptiveLimiter;
        if (adaptive != null) adaptive.reset();
    }
}
