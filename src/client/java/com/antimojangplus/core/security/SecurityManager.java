package com.antimojangplus.core.security;

import com.antimojangplus.core.policy.AuditLog;
import com.antimojangplus.core.policy.SecurityMetrics;
import com.antimojangplus.monitoring.AbuseTracker;
import com.antimojangplus.monitoring.SecurityLogger;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central security orchestrator. All modules report through this class so
 * violations, rate limits and decisions share one policy and one log stream.
 *
 * <p>Fail-secure behaviour: unknown modules and unset flags default to enabled,
 * unless the user paused all protections (panic mode or safe mode). Blocking is
 * configurable and is never a destructive punishment.</p>
 */
public final class SecurityManager {

    private static final SecurityManager INSTANCE = new SecurityManager();

    private final Map<SecurityModule, Boolean> enabled = new EnumMap<>(SecurityModule.class);
    private final AbuseTracker abuseTracker = new AbuseTracker(10, 10_000L, 512);
    private final Map<String, Integer> violationCounts = new ConcurrentHashMap<>();
    private final SecurityMetrics metrics = new SecurityMetrics();
    private volatile boolean abuseBlockingEnabled = true;
    private volatile boolean paused = false;
    private volatile String pauseReason = "";

    private SecurityManager() {
        for (SecurityModule module : SecurityModule.values()) {
            enabled.put(module, module.isDefaultEnabled());
        }
    }

    public static SecurityManager getInstance() {
        return INSTANCE;
    }

    public boolean isModuleEnabled(SecurityModule module) {
        if (paused) return false;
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

    /** Runtime pause used by panic mode and safe mode; never edits the config file. */
    public void setPaused(boolean value, String reason) {
        this.paused = value;
        this.pauseReason = value && reason != null ? reason : "";
    }

    public boolean isPaused() {
        return paused;
    }

    public String getPauseReason() {
        return pauseReason;
    }

    public boolean togglePaused(String reason) {
        setPaused(!paused, reason);
        return paused;
    }

    public SecurityMetrics getMetrics() {
        return metrics;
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
        reportBlock(module, "policy", subject, detail);
    }

    /** Record a blocked request with module, rule id and a short reason (SEC-13). */
    public void reportBlock(SecurityModule module, String rule, String subject, String detail) {
        String moduleName = module == null ? "general" : module.name();
        String key = moduleName + ":" + (subject == null ? "unknown" : subject);
        violationCounts.merge(key, 1, (a, b) -> a >= Integer.MAX_VALUE ? a : a + b);
        if (violationCounts.size() > 512) violationCounts.clear();
        metrics.recordBlock(moduleName);
        SecurityLogger.block(moduleName, rule == null ? "policy" : rule,
                subject == null ? "unknown" : subject,
                detail == null ? "" : detail);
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

    /** Clear in-memory log viewer entries and counters (dashboard action). */
    public void clearDiagnostics() {
        AuditLog.clear();
        metrics.reset();
    }
}
