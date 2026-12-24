package com.antimojangplus.core.policy;

import com.antimojangplus.core.config.SecuritySettings;

import java.util.ArrayList;
import java.util.List;

/**
 * Non-blocking warnings for risky setting combinations (CFG-09, CFG-15).
 * Each warning carries a one-click fix id that the UI can apply.
 */
public final class RiskWarnings {
    private RiskWarnings() {}

    public enum Level {
        INFO,
        WARN,
        HIGH
    }

    public record Warning(String id, String messageKey, Level level, String fixId) {}

    public static final String FIX_ALLOWLIST_ONLY = "allowlistOnly";
    public static final String FIX_ENABLE_SPOOF = "enableSpoof";
    public static final String FIX_SIGNING_ON = "signingOn";
    public static final String FIX_DEBUG_OFF = "debugCommandOff";
    public static final String FIX_RATE_LIMIT_ON = "rateLimitOn";

    public static List<Warning> evaluate(SecuritySettings s) {
        List<Warning> warnings = new ArrayList<>();
        if (s == null) return warnings;
        if (s.isAllowAllBlockedServers()) {
            warnings.add(new Warning("allowAllBlockedServers", "antimojangplus.warning.allowAll", Level.HIGH, FIX_ALLOWLIST_ONLY));
        }
        if (!s.isSpoofAsVanilla()) {
            warnings.add(new Warning("spoofOff", "antimojangplus.warning.spoofOff", Level.INFO, FIX_ENABLE_SPOOF));
        }
        if (s.getSigningMode() == SecuritySettings.SigningMode.OFF) {
            warnings.add(new Warning("signingOff", "antimojangplus.warning.signingOff", Level.WARN, FIX_SIGNING_ON));
        }
        if (s.isDebugCommand()) {
            warnings.add(new Warning("debugCommand", "antimojangplus.warning.debugCommand", Level.WARN, FIX_DEBUG_OFF));
        }
        if (!s.isPacketRateLimitEnabled()) {
            warnings.add(new Warning("rateLimitOff", "antimojangplus.warning.rateLimitOff", Level.WARN, FIX_RATE_LIMIT_ON));
        }
        return warnings;
    }

    /** Apply a one-click fix. Returns true when the fix id was known. */
    public static boolean applyFix(String fixId, SecuritySettings s) {
        if (fixId == null || s == null) return false;
        switch (fixId) {
            case FIX_ALLOWLIST_ONLY -> s.setAllowAllBlockedServers(false);
            case FIX_ENABLE_SPOOF -> s.setSpoofAsVanilla(true);
            case FIX_SIGNING_ON -> s.setSigningMode(SecuritySettings.SigningMode.SIGN);
            case FIX_DEBUG_OFF -> s.setDebugCommand(false);
            case FIX_RATE_LIMIT_ON -> s.setPacketRateLimitEnabled(true);
            default -> {
                return false;
            }
        }
        return true;
    }
}
