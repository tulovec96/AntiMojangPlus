package com.antimojangplus.core.policy;

import com.antimojangplus.core.config.SecuritySettings;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One-click setting presets (CFG-05). Presets change protection values only;
 * user data such as custom domains and whitelisted mods is preserved.
 */
public final class SettingsPresets {
    private SettingsPresets() {}

    public enum Preset {
        BALANCED,
        MAX_PRIVACY,
        COMPATIBILITY,
        CUSTOM
    }

    public static void apply(Preset preset, SecuritySettings settings) {
        if (preset == null || preset == Preset.CUSTOM) return;
        Set<String> domains = new HashSet<>(settings.getCustomDomains());
        Set<String> whitelisted = new HashSet<>(settings.getWhitelistedMods());
        boolean onboardingDone = settings.isOnboardingDone();
        boolean tokenWarningShown = settings.isTokenWarningShown();

        settings.copyFrom(new SecuritySettings());
        settings.setCustomDomains(domains);
        settings.setWhitelistedMods(whitelisted);
        settings.setOnboardingDone(onboardingDone);
        settings.setTokenWarningShown(tokenWarningShown);

        switch (preset) {
            case BALANCED -> {
                // Defaults already applied by copyFrom(new SecuritySettings()).
            }
            case MAX_PRIVACY -> {
                settings.setSpoofAsVanilla(true);
                settings.setSigningMode(SecuritySettings.SigningMode.OFF);
                settings.setShowToasts(false);
                settings.setStripServerPackFonts(true);
                settings.setMaxPacketsPerSecond(5_000);
                settings.setPacketBurstSize(5_000);
                settings.setMaxPacketsPerChannel(1_000);
                settings.setChannelRateLimitEnabled(true);
                settings.setAdaptiveRateLimitEnabled(true);
                settings.setAbuseBlockingEnabled(true);
                settings.setDebugAlerts(false);
                settings.setDebugCommand(false);
            }
            case COMPATIBILITY -> {
                settings.setSpoofAsVanilla(false);
                settings.setSigningMode(SecuritySettings.SigningMode.SIGN);
                settings.setFakeDefaultKeybinds(false);
                settings.setMeteorFix(false);
                settings.setStripServerPackFonts(false);
                settings.setPacketRateLimitEnabled(false);
                settings.setChannelRateLimitEnabled(false);
                settings.setAdaptiveRateLimitEnabled(false);
                settings.setAbuseBlockingEnabled(false);
                settings.setMaxPacketsPerSecond(20_000);
                settings.setPacketBurstSize(20_000);
                settings.setStripModShaders(false);
            }
            default -> {
            }
        }
    }

    /** Human-readable list of changed settings keys between two settings objects. */
    public static List<String> diff(SecuritySettings before, SecuritySettings after) {
        return ConfigDiff.changedKeys(before.toJson(), after.toJson());
    }

    public static String describePreset(Preset preset) {
        return switch (preset) {
            case BALANCED -> "balanced";
            case MAX_PRIVACY -> "max_privacy";
            case COMPATIBILITY -> "compatibility";
            case CUSTOM -> "custom";
        };
    }
}
