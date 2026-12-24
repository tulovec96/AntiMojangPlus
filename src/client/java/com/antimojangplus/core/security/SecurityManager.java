package com.antimojangplus.core.security;

import com.antimojangplus.monitoring.AbuseTracker;
import com.antimojangplus.monitoring.SecurityLogger;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central security orchestrator. All modules report through this class so
 * violations, rate limits and decisions share one policy and one log stream.
 *
 * <p>Fail-secure behaviour: unknown modules and unset flags default to enabled.
 * Blocking is configurable and is never a destructive punishment (it only drops
 * or rejects the single offending request).</p>
 */
public final class SecurityManager {

    private static final SecurityManager INSTANCE = new SecurityManager();

    private final Map<SecurityModule, Boolean> enabled = new EnumMap<>(SecurityModule.class);
    private final AbuseTracker abuseTracker = new AbuseTracker(10, 10_000L, 512);
    private final Map<String, Integer> violationCounts = new ConcurrentHashMap<>();
    private volatile boolean abuseBlockingEnabled = true;

    private SecurityManager() {
        for (SecurityModule module : SecurityModule.values()) {
            enabled.put(module, module.isDefaultEnabled());
        }
    }

    public static SecurityManager getInstance() {
        return INSTANCE;
    }

    public boolean isModuleEnabled(SecurityModule module) {
        if (module == null) return true; // fail secure
        return enabled.getOrDefault(module, true);
    }

    public void setModuleEnabled(SecurityModule module, boolean value) {
        if (module != null) enabled.put(module, value);
    }

    public void setAbuseBlockingEnabled(boolean value) {
        this.abuseBlockingEnabled = value;
    }

    public boolean isAbuseBlockingEnabled() {
        return abuseBlockingEnabled;
    }

    public SecurityDecision decide(SecurityModule module, String subject) {
        if (!isModuleEnabled(module)) return SecurityDecision.ALLOW;
        AbuseTracker.Response response = abuseTracker.record(subject, System.currentTimeMillis(), abuseBlockingEnabled);
        return switch (response) {
            case ALLOW -> SecurityDecision.ALLOW;
            case LOG_ONLY -> SecurityDecision.LOG_ONLY;
            case THROTTLE -> SecurityDecision.BLOCK;
        };
    }

    public void reportViolation(SecurityModule module, String subject, String detail) {
        String key = (module == null ? "unknown" : module.name()) + ":" + (subject == null ? "unknown" : subject);
        violationCounts.merge(key, 1, (a, b) -> a >= Integer.MAX_VALUE ? a : a + b);
        if (violationCounts.size() > 512) violationCounts.clear();
        SecurityLogger.security(module == null ? "general" : module.name(),
                (subject == null ? "unknown" : subject) + " - " + (detail == null ? "" : detail));
        abuseTracker.record(subject == null ? "unknown" : subject, System.currentTimeMillis(), abuseBlockingEnabled);
    }

    public int getViolationCount(SecurityModule module, String subject) {
        String key = (module == null ? "unknown" : module.name()) + ":" + (subject == null ? "unknown" : subject);
        return violationCounts.getOrDefault(key, 0);
    }

    public void resetRuntimeState() {
        abuseTracker.reset();
        violationCounts.clear();
    }
}
