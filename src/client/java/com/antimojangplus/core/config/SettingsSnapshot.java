package com.antimojangplus.core.config;

/**
 * Immutable snapshot of hot-path settings (ARCH-02).
 * Packet and URL guard code reads this instead of shared mutable settings.
 */
public final class SettingsSnapshot {

    public final boolean blockLocalPackUrls;
    public final boolean stripModShaders;
    public final boolean stripServerPackFonts;
    public final boolean isolatePackCache;
    public final boolean packetRateLimitEnabled;
    public final boolean channelRateLimitEnabled;
    public final boolean adaptiveRateLimitEnabled;
    public final boolean abuseBlockingEnabled;
    public final boolean translationProtection;
    public final boolean showAlerts;
    public final boolean showToasts;
    public final boolean logDetections;
    public final boolean debugAlerts;
    public final boolean allowAllBlockedServers;
    public final boolean bypassNameBan;
    public final boolean disableTelemetry;
    public final boolean spoofAsVanilla;
    public final boolean profilesEnabled;
    public final boolean rulesEnabled;
    public final boolean reduceMotion;
    public final boolean signingOff;
    public final int maxPacketsPerSecond;
    public final int packetBurstSize;
    public final int maxPacketsPerChannel;
    public final int maxPacketBytes;
    public final SecuritySettings.WhitelistMode whitelistMode;
    public final SecuritySettings.StripMode packStripMode;

    private SettingsSnapshot(SecuritySettings s) {
        this.blockLocalPackUrls = s.isBlockLocalPackUrls();
        this.stripModShaders = s.isStripModShaders();
        this.stripServerPackFonts = s.isStripServerPackFonts();
        this.isolatePackCache = s.isIsolatePackCache();
        this.packetRateLimitEnabled = s.isPacketRateLimitEnabled();
        this.channelRateLimitEnabled = s.isChannelRateLimitEnabled();
        this.adaptiveRateLimitEnabled = s.isAdaptiveRateLimitEnabled();
        this.abuseBlockingEnabled = s.isAbuseBlockingEnabled();
        this.translationProtection = s.isTranslationProtectionEnabled();
        this.showAlerts = s.isShowAlerts();
        this.showToasts = s.isShowToasts();
        this.logDetections = s.isLogDetections();
        this.debugAlerts = s.isDebugAlerts();
        this.allowAllBlockedServers = s.isAllowAllBlockedServers();
        this.bypassNameBan = s.isBypassNameBan();
        this.disableTelemetry = s.isDisableTelemetry();
        this.spoofAsVanilla = s.isSpoofAsVanilla();
        this.profilesEnabled = s.isProfilesEnabled();
        this.rulesEnabled = s.isRulesEnabled();
        this.reduceMotion = s.isReduceMotion();
        this.signingOff = s.shouldNotSign();
        this.maxPacketsPerSecond = s.getMaxPacketsPerSecond();
        this.packetBurstSize = s.getPacketBurstSize();
        this.maxPacketsPerChannel = s.getMaxPacketsPerChannel();
        this.maxPacketBytes = s.getMaxPacketBytes();
        this.whitelistMode = s.getWhitelistMode();
        this.packStripMode = s.getPackStripMode();
    }

    public static SettingsSnapshot from(SecuritySettings settings) {
        return new SettingsSnapshot(settings == null ? new SecuritySettings() : settings);
    }

    public static final SettingsSnapshot DEFAULTS = from(new SecuritySettings());
}
