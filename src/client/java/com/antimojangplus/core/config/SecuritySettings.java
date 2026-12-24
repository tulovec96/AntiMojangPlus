package com.antimojangplus.core.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.HashSet;
import java.util.Set;

import static com.antimojangplus.core.config.SecurityConstants.Brands.*;

/**
 * Settings for client spoofing and privacy protection.
 */
public class SecuritySettings {

    /**
     * Signing modes for chat messages.
     * Controls whether messages are cryptographically signed.
     *
     * <p>ON_DEMAND was removed: it could not be implemented without either a
     * server-detectable fingerprint (auto-upgrade based on attacker-controlled
     * system chat) or breaking on every proxy network (login flag is set by the
     * proxy, not the backend). Users who want maximum privacy set OFF and
     * accept that some servers will reject their chats; users who want chat to
     * just work set SIGN. The mod no longer tries to straddle the two.</p>
     */
    public enum SigningMode {
        /** Always sign messages (chat reportable to Mojang). Default. */
        SIGN,
        /** Never sign messages (may break on strict servers). */
        OFF
    }

    /**
     * Whitelist modes for mod filtering.
     * Controls which mods are allowed through the whitelist.
     */
    public enum WhitelistMode {
        /** Whitelist disabled - all mod content blocked */
        OFF,
        /** Auto-whitelist mods that have registered network channels */
        AUTO,
        /** Manual whitelist - only explicitly selected mods allowed */
        CUSTOM
    }

    /**
     * Bypass Server Pack Requirement modes.
     * Controls whether server-pushed resource packs have their visual/audio content
     * stripped (textures/sounds/models/fonts removed; lang data still applied so
     * translation-key probes resolve vanilla-identically).
     * In all modes the user can toggle any server pack in the resource pack menu;
     * the mode only decides the initial state and whether a consent overlay appears.
     */
    public enum StripMode {
        /** Default vanilla behavior on push. User may still toggle the pack off via the
         *  resource pack menu to strip it while keeping lang loaded. */
        MANUAL,
        /** Consent screen asks on push. Pack is stripped until the user opts in. */
        ASK,
        /** No consent screen. Pack is always stripped; user may still toggle it on. */
        ALWAYS_ON
    }

    // Brand spoofing — when true, the client advertises a vanilla brand and blocks
    // ALL outbound custom payloads. When false, the natural Fabric brand passes
    // through and channels are filtered via the Whitelist tab (Block All / Auto /
    // Custom). The UI prevents spoofAsVanilla=true while the whitelist is in
    // Auto/Custom — the resulting state would be incoherent (vanilla brand
    // advertising selective mod channels).
    private boolean spoofAsVanilla = false;

    // Resource pack protection
    private boolean isolatePackCache = true;
    private boolean blockLocalPackUrls = true;
    // Strip server-pack shader overrides of non-whitelisted mods (defeats GPU-DoS / GUI-crash shaders).
    private boolean stripModShaders = true;

    // Key resolution protection
    private boolean translationProtection = true;
    private boolean fakeDefaultKeybinds = true;  // Spoof vanilla keybinds to default values
    private boolean meteorFix = true;  // Block Meteor's broken key resolution protection

    // Strip Server Pack
    // Pack is still downloaded + cached by vanilla (fingerprint-normal), lang is loaded
    // into ClientLanguage as a vanilla client would; only textures/sounds/models/fonts
    // are filtered out via LangOnlyPackResources.
    private StripMode packStripMode = StripMode.MANUAL;

    // Alerts
    private boolean showAlerts = true;
    private boolean showToasts = true;
    private boolean logDetections = true;
    private boolean debugAlerts = false;

    // Debug — when false the /antimojangplus client command is not registered at all.
    private boolean debugCommand = false;

    // Chat Signing
    private SigningMode signingMode = SigningMode.SIGN;

    // Privacy
    private boolean disableTelemetry = true;

    // Merged NCR-derived option: skip the local name-ban UI gate.
    private boolean bypassNameBan = true;

    // Merged AnarchyMod-derived option: local allowed server domains.
    private Set<String> customDomains = new HashSet<>();

    // Merged AnarchyMod-derived option: allow every server on Mojang's blocked list.
    private boolean allowAllBlockedServers = true;

    // Unified network protection: inbound packet rate limiting (anti resource exhaustion).
    private boolean packetRateLimitEnabled = true;
    private int maxPacketsPerSecond = 10_000;
    private int packetBurstSize = 10_000;
    private boolean channelRateLimitEnabled = true;
    private int maxPacketsPerChannel = 2_000;
    private boolean adaptiveRateLimitEnabled = true;
    private int maxPacketBytes = 2_097_152;

    // Unified anti-abuse policy: when false, violations are only logged.
    private boolean abuseBlockingEnabled = true;

    // Resource-pack protection extras
    private boolean stripServerPackFonts = false;

    // Server profiles and local rules (data only, no remote fetch)
    private boolean profilesEnabled = true;
    private boolean rulesEnabled = false;

    // UI / privacy state
    private boolean onboardingDone = false;
    private boolean tokenWarningShown = false;
    private boolean reduceMotion = false;
    private boolean configBackupsEnabled = true;

    // UI Settings
    private int buttonX = -1;
    private int buttonY = -1;

    // One-time hints (persisted, never shown again)
    private boolean alertHintShown = false;

    // Whitelist settings
    private WhitelistMode whitelistMode = WhitelistMode.AUTO;
    // Snapshot of whitelistMode taken when spoofAsVanilla flipped on, so we can
    // restore it when the user toggles spoofAsVanilla off. Null when spoofAsVanilla
    // is currently false. Block-All (WhitelistMode.OFF) is the implicit override
    // used while spoofAsVanilla is on and is not user-selectable from the UI.
    private WhitelistMode previousWhitelistMode = null;
    private Set<String> whitelistedMods = new HashSet<>();

    public SecuritySettings() {}

    public boolean isSpoofAsVanilla() { return spoofAsVanilla; }
    public void setSpoofAsVanilla(boolean spoofAsVanilla) {
        if (this.spoofAsVanilla == spoofAsVanilla) return;
        if (spoofAsVanilla) {
            // Off -> On: remember the user's current whitelist choice so we can
            // restore it later, then force the Block-All override.
            if (this.whitelistMode != WhitelistMode.OFF) {
                this.previousWhitelistMode = this.whitelistMode;
            }
            this.whitelistMode = WhitelistMode.OFF;
        } else {
            // On -> Off: restore the user's prior whitelist choice. Default to
            // AUTO if there is no remembered choice (or it was somehow OFF) so
            // the user is never left in the now-unreachable Block-All state.
            WhitelistMode restored = this.previousWhitelistMode;
            if (restored == null || restored == WhitelistMode.OFF) {
                restored = WhitelistMode.AUTO;
            }
            this.whitelistMode = restored;
            this.previousWhitelistMode = null;
        }
        this.spoofAsVanilla = spoofAsVanilla;
    }

    public boolean isIsolatePackCache() { return isolatePackCache; }
    public void setIsolatePackCache(boolean isolatePackCache) { this.isolatePackCache = isolatePackCache; }

    public boolean isBlockLocalPackUrls() { return blockLocalPackUrls; }
    public void setBlockLocalPackUrls(boolean blockLocalPackUrls) { this.blockLocalPackUrls = blockLocalPackUrls; }

    public boolean isStripModShaders() { return stripModShaders; }
    public void setStripModShaders(boolean stripModShaders) { this.stripModShaders = stripModShaders; }

    public boolean isTranslationProtectionEnabled() { return translationProtection; }
    public void setTranslationProtection(boolean enabled) { this.translationProtection = enabled; }

    public boolean isFakeDefaultKeybinds() { return fakeDefaultKeybinds; }
    public void setFakeDefaultKeybinds(boolean enabled) { this.fakeDefaultKeybinds = enabled; }

    public boolean isMeteorFix() { return meteorFix; }
    public void setMeteorFix(boolean enabled) { this.meteorFix = enabled; }

    public StripMode getPackStripMode() { return packStripMode; }
    public void setPackStripMode(StripMode mode) { this.packStripMode = mode != null ? mode : StripMode.MANUAL; }

    public boolean isShowAlerts() { return showAlerts; }
    public void setShowAlerts(boolean showAlerts) { this.showAlerts = showAlerts; }

    public boolean isShowToasts() { return showToasts; }
    public void setShowToasts(boolean showToasts) { this.showToasts = showToasts; }

    public boolean isLogDetections() { return logDetections; }
    public void setLogDetections(boolean logDetections) { this.logDetections = logDetections; }

    public boolean isDebugAlerts() { return debugAlerts; }
    public void setDebugAlerts(boolean debugAlerts) { this.debugAlerts = debugAlerts; }

    public boolean isDebugCommand() { return debugCommand; }
    public void setDebugCommand(boolean debugCommand) { this.debugCommand = debugCommand; }

    // Signing mode methods
    public SigningMode getSigningMode() { return signingMode; }
    public void setSigningMode(SigningMode mode) { this.signingMode = mode; }

    public boolean shouldNotSign() {
        return signingMode == SigningMode.OFF;
    }

    public boolean isDisableTelemetry() { return disableTelemetry; }
    public void setDisableTelemetry(boolean disableTelemetry) { this.disableTelemetry = disableTelemetry; }

    public boolean isBypassNameBan() { return bypassNameBan; }
    public void setBypassNameBan(boolean bypassNameBan) { this.bypassNameBan = bypassNameBan; }

    public Set<String> getCustomDomains() { return customDomains; }
    public void setCustomDomains(Set<String> domains) { this.customDomains = domains != null ? domains : new HashSet<>(); }

    public boolean isAllowAllBlockedServers() { return allowAllBlockedServers; }
    public void setAllowAllBlockedServers(boolean allow) { this.allowAllBlockedServers = allow; }

    public boolean isPacketRateLimitEnabled() { return packetRateLimitEnabled; }
    public void setPacketRateLimitEnabled(boolean enabled) { this.packetRateLimitEnabled = enabled; }
    public int getMaxPacketsPerSecond() { return maxPacketsPerSecond; }
    public void setMaxPacketsPerSecond(int limit) { this.maxPacketsPerSecond = limit; }

    public int getPacketBurstSize() { return packetBurstSize; }
    public void setPacketBurstSize(int size) { this.packetBurstSize = size; }

    public boolean isChannelRateLimitEnabled() { return channelRateLimitEnabled; }
    public void setChannelRateLimitEnabled(boolean enabled) { this.channelRateLimitEnabled = enabled; }

    public int getMaxPacketsPerChannel() { return maxPacketsPerChannel; }
    public void setMaxPacketsPerChannel(int limit) { this.maxPacketsPerChannel = limit; }

    public boolean isAdaptiveRateLimitEnabled() { return adaptiveRateLimitEnabled; }
    public void setAdaptiveRateLimitEnabled(boolean enabled) { this.adaptiveRateLimitEnabled = enabled; }

    public int getMaxPacketBytes() { return maxPacketBytes; }
    public void setMaxPacketBytes(int bytes) { this.maxPacketBytes = bytes; }

    public boolean isAbuseBlockingEnabled() { return abuseBlockingEnabled; }
    public void setAbuseBlockingEnabled(boolean enabled) { this.abuseBlockingEnabled = enabled; }

    public boolean isStripServerPackFonts() { return stripServerPackFonts; }
    public void setStripServerPackFonts(boolean strip) { this.stripServerPackFonts = strip; }

    public boolean isProfilesEnabled() { return profilesEnabled; }
    public void setProfilesEnabled(boolean enabled) { this.profilesEnabled = enabled; }

    public boolean isRulesEnabled() { return rulesEnabled; }
    public void setRulesEnabled(boolean enabled) { this.rulesEnabled = enabled; }

    public boolean isOnboardingDone() { return onboardingDone; }
    public void setOnboardingDone(boolean done) { this.onboardingDone = done; }

    public boolean isTokenWarningShown() { return tokenWarningShown; }
    public void setTokenWarningShown(boolean shown) { this.tokenWarningShown = shown; }

    public boolean isReduceMotion() { return reduceMotion; }
    public void setReduceMotion(boolean reduceMotion) { this.reduceMotion = reduceMotion; }

    public boolean isConfigBackupsEnabled() { return configBackupsEnabled; }
    public void setConfigBackupsEnabled(boolean enabled) { this.configBackupsEnabled = enabled; }

    public int[] getButtonPosition() {
        if (buttonX < 0 || buttonY < 0) return null;
        return new int[] { buttonX, buttonY };
    }

    public void setButtonPosition(int x, int y) {
        this.buttonX = x;
        this.buttonY = y;
    }

    // Alert hint methods
    public boolean isAlertHintShown() { return alertHintShown; }
    public void setAlertHintShown(boolean shown) { this.alertHintShown = shown; }

    // Whitelist methods
    public WhitelistMode getWhitelistMode() { return whitelistMode; }
    public void setWhitelistMode(WhitelistMode mode) { this.whitelistMode = mode; }

    /** Convenience: returns true when whitelist is active (AUTO or ON) */
    public boolean isWhitelistEnabled() { return whitelistMode != WhitelistMode.OFF; }

    public Set<String> getWhitelistedMods() { return whitelistedMods; }
    public void setWhitelistedMods(Set<String> mods) { this.whitelistedMods = mods != null ? mods : new HashSet<>(); }

    /** Returns true only in ON mode when mod is in the manual set */
    public boolean isModWhitelisted(String modId) {
        return whitelistMode == WhitelistMode.CUSTOM && modId != null && whitelistedMods.contains(modId);
    }

    public String getEffectiveBrand() {
        return spoofAsVanilla ? VANILLA : FABRIC;
    }

    public boolean isVanillaMode() {
        return spoofAsVanilla;
    }

    public boolean isFabricMode() {
        return !spoofAsVanilla;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("spoofAsVanilla", spoofAsVanilla);
        json.addProperty("isolatePackCache", isolatePackCache);
        json.addProperty("blockLocalPackUrls", blockLocalPackUrls);
        json.addProperty("stripModShaders", stripModShaders);
        json.addProperty("translationProtection", translationProtection);
        json.addProperty("fakeDefaultKeybinds", fakeDefaultKeybinds);
        json.addProperty("meteorFix", meteorFix);
        json.addProperty("packStripMode", packStripMode.name());
        json.addProperty("showAlerts", showAlerts);
        json.addProperty("showToasts", showToasts);
        json.addProperty("logDetections", logDetections);
        json.addProperty("debugAlerts", debugAlerts);
        json.addProperty("debugCommand", debugCommand);
        json.addProperty("signingMode", signingMode.name());
        json.addProperty("disableTelemetry", disableTelemetry);
        json.addProperty("bypassNameBan", bypassNameBan);
        json.addProperty("allowAllBlockedServers", allowAllBlockedServers);
        json.addProperty("packetRateLimitEnabled", packetRateLimitEnabled);
        json.addProperty("maxPacketsPerSecond", maxPacketsPerSecond);
        json.addProperty("packetBurstSize", packetBurstSize);
        json.addProperty("channelRateLimitEnabled", channelRateLimitEnabled);
        json.addProperty("maxPacketsPerChannel", maxPacketsPerChannel);
        json.addProperty("adaptiveRateLimitEnabled", adaptiveRateLimitEnabled);
        json.addProperty("maxPacketBytes", maxPacketBytes);
        json.addProperty("abuseBlockingEnabled", abuseBlockingEnabled);
        json.addProperty("stripServerPackFonts", stripServerPackFonts);
        json.addProperty("profilesEnabled", profilesEnabled);
        json.addProperty("rulesEnabled", rulesEnabled);
        json.addProperty("onboardingDone", onboardingDone);
        json.addProperty("tokenWarningShown", tokenWarningShown);
        json.addProperty("reduceMotion", reduceMotion);
        json.addProperty("configBackupsEnabled", configBackupsEnabled);
        JsonArray domainsArray = new JsonArray();
        for (String domain : customDomains) {
            domainsArray.add(domain);
        }
        json.add("customDomains", domainsArray);
        json.addProperty("buttonX", buttonX);
        json.addProperty("buttonY", buttonY);
        json.addProperty("alertHintShown", alertHintShown);

        // Whitelist settings
        json.addProperty("whitelistMode", whitelistMode.name());
        if (previousWhitelistMode != null) {
            json.addProperty("previousWhitelistMode", previousWhitelistMode.name());
        }
        JsonArray modsArray = new JsonArray();
        for (String modId : whitelistedMods) {
            modsArray.add(modId);
        }
        json.add("whitelistedMods", modsArray);

        return json;
    }

    public static SecuritySettings fromJson(JsonObject json) {
        SecuritySettings s = new SecuritySettings();
        if (json.has("spoofAsVanilla")) {
            s.spoofAsVanilla = json.get("spoofAsVanilla").getAsBoolean();
        } else if (json.has("spoofBrand")) {
            // Legacy migration: old spoofBrand + customBrand collapse into a single toggle.
            // spoofAsVanilla=true iff the old config was actively spoofing AND spoofing to vanilla.
            boolean sb = json.get("spoofBrand").getAsBoolean();
            String cb = json.has("customBrand") ? json.get("customBrand").getAsString() : FABRIC;
            s.spoofAsVanilla = sb && VANILLA.equalsIgnoreCase(cb);
        }
        if (json.has("isolatePackCache")) s.isolatePackCache = json.get("isolatePackCache").getAsBoolean();
        if (json.has("blockLocalPackUrls")) s.blockLocalPackUrls = json.get("blockLocalPackUrls").getAsBoolean();
        if (json.has("stripModShaders")) s.stripModShaders = json.get("stripModShaders").getAsBoolean();
        // Legacy support
        if (json.has("spoofLocalPackUrls")) s.blockLocalPackUrls = json.get("spoofLocalPackUrls").getAsBoolean();
        if (json.has("translationProtection")) s.translationProtection = json.get("translationProtection").getAsBoolean();
        // Legacy support
        if (json.has("blockTranslationExploit")) s.translationProtection = json.get("blockTranslationExploit").getAsBoolean();
        if (json.has("fakeDefaultKeybinds")) s.fakeDefaultKeybinds = json.get("fakeDefaultKeybinds").getAsBoolean();
        if (json.has("meteorFix")) s.meteorFix = json.get("meteorFix").getAsBoolean();
        // Bypass Server Pack Requirement (tri-state, with backward-compat migrations)
        if (json.has("packStripMode")) {
            String raw = json.get("packStripMode").getAsString();
            // Legacy OFF/ON enum values from the unreleased staged version.
            s.packStripMode = switch (raw) {
                case "OFF" -> StripMode.MANUAL;
                case "ON"  -> StripMode.ALWAYS_ON;
                default    -> {
                    try {
                        yield StripMode.valueOf(raw);
                    } catch (IllegalArgumentException e) {
                        yield StripMode.MANUAL;
                    }
                }
            };
        } else if (json.has("fakeAcceptResourcePack")) {
            boolean legacyEnabled = json.get("fakeAcceptResourcePack").getAsBoolean();
            boolean legacyOverlay = !json.has("showPackAcceptOverlay")
                    || json.get("showPackAcceptOverlay").getAsBoolean();
            s.packStripMode = !legacyEnabled ? StripMode.MANUAL
                    : (legacyOverlay ? StripMode.ASK : StripMode.ALWAYS_ON);
        }
        if (json.has("showAlerts")) s.showAlerts = json.get("showAlerts").getAsBoolean();
        if (json.has("showToasts")) s.showToasts = json.get("showToasts").getAsBoolean();
        if (json.has("logDetections")) s.logDetections = json.get("logDetections").getAsBoolean();
        if (json.has("debugAlerts")) s.debugAlerts = json.get("debugAlerts").getAsBoolean();
        if (json.has("debugCommand")) s.debugCommand = json.get("debugCommand").getAsBoolean();
        if (json.has("signingMode")) {
            String mode = json.get("signingMode").getAsString();
            // Legacy migrations:
            //   NO_KEY / NO_SIGN  → OFF  (old enum values)
            //   ON_DEMAND         → SIGN (removed: see SigningMode javadoc)
            //   unknown           → SIGN (safe default — chat just works)
            if ("NO_KEY".equals(mode) || "NO_SIGN".equals(mode) || "OFF".equals(mode)) {
                s.signingMode = SigningMode.OFF;
            } else {
                s.signingMode = SigningMode.SIGN;
            }
        }
        if (json.has("disableTelemetry")) s.disableTelemetry = json.get("disableTelemetry").getAsBoolean();
        if (json.has("bypassNameBan")) s.bypassNameBan = json.get("bypassNameBan").getAsBoolean();
        if (json.has("allowAllBlockedServers")) s.allowAllBlockedServers = json.get("allowAllBlockedServers").getAsBoolean();
        if (json.has("packetRateLimitEnabled")) s.packetRateLimitEnabled = json.get("packetRateLimitEnabled").getAsBoolean();
        if (json.has("maxPacketsPerSecond")) s.maxPacketsPerSecond = json.get("maxPacketsPerSecond").getAsInt();
        if (json.has("packetBurstSize")) s.packetBurstSize = json.get("packetBurstSize").getAsInt();
        if (json.has("channelRateLimitEnabled")) s.channelRateLimitEnabled = json.get("channelRateLimitEnabled").getAsBoolean();
        if (json.has("maxPacketsPerChannel")) s.maxPacketsPerChannel = json.get("maxPacketsPerChannel").getAsInt();
        if (json.has("adaptiveRateLimitEnabled")) s.adaptiveRateLimitEnabled = json.get("adaptiveRateLimitEnabled").getAsBoolean();
        if (json.has("maxPacketBytes")) s.maxPacketBytes = json.get("maxPacketBytes").getAsInt();
        if (json.has("abuseBlockingEnabled")) s.abuseBlockingEnabled = json.get("abuseBlockingEnabled").getAsBoolean();
        if (json.has("stripServerPackFonts")) s.stripServerPackFonts = json.get("stripServerPackFonts").getAsBoolean();
        if (json.has("profilesEnabled")) s.profilesEnabled = json.get("profilesEnabled").getAsBoolean();
        if (json.has("rulesEnabled")) s.rulesEnabled = json.get("rulesEnabled").getAsBoolean();
        if (json.has("onboardingDone")) s.onboardingDone = json.get("onboardingDone").getAsBoolean();
        if (json.has("tokenWarningShown")) s.tokenWarningShown = json.get("tokenWarningShown").getAsBoolean();
        if (json.has("reduceMotion")) s.reduceMotion = json.get("reduceMotion").getAsBoolean();
        if (json.has("configBackupsEnabled")) s.configBackupsEnabled = json.get("configBackupsEnabled").getAsBoolean();
        if (json.has("customDomains") && json.get("customDomains").isJsonArray()) {
            s.customDomains = new HashSet<>();
            JsonArray domainsArray = json.getAsJsonArray("customDomains");
            for (int i = 0; i < domainsArray.size() && s.customDomains.size() < 256; i++) {
                try {
                    if (domainsArray.get(i).isJsonPrimitive() && domainsArray.get(i).getAsJsonPrimitive().isString()) {
                        s.customDomains.add(domainsArray.get(i).getAsString());
                    }
                } catch (Exception ignored) {}
            }
        }
        if (json.has("buttonX")) s.buttonX = json.get("buttonX").getAsInt();
        if (json.has("buttonY")) s.buttonY = json.get("buttonY").getAsInt();
        if (json.has("alertHintShown")) s.alertHintShown = json.get("alertHintShown").getAsBoolean();

        // Whitelist settings (new tri-state, with backward compat for old boolean)
        if (json.has("whitelistMode")) {
            String modeStr = json.get("whitelistMode").getAsString();
            if ("ON".equals(modeStr)) modeStr = "CUSTOM";
            try {
                s.whitelistMode = WhitelistMode.valueOf(modeStr);
            } catch (IllegalArgumentException e) {
                s.whitelistMode = WhitelistMode.OFF;
            }
        } else if (json.has("whitelistEnabled")) {
            s.whitelistMode = json.get("whitelistEnabled").getAsBoolean() ? WhitelistMode.CUSTOM : WhitelistMode.OFF;
        }
        if (json.has("previousWhitelistMode")) {
            String prevStr = json.get("previousWhitelistMode").getAsString();
            try {
                WhitelistMode prev = WhitelistMode.valueOf(prevStr);
                // OFF is never a meaningful "previous" (it's the override state) — drop it.
                if (prev != WhitelistMode.OFF) {
                    s.previousWhitelistMode = prev;
                }
            } catch (IllegalArgumentException ignored) {
                // unknown enum value — leave null
            }
        }
        if (json.has("whitelistedMods")) {
            JsonArray modsArray = json.getAsJsonArray("whitelistedMods");
            s.whitelistedMods = new HashSet<>();
            for (int i = 0; i < modsArray.size(); i++) {
                s.whitelistedMods.add(modsArray.get(i).getAsString());
            }
        }

        return s;
    }

    public void copyFrom(SecuritySettings other) {
        this.spoofAsVanilla = other.spoofAsVanilla;
        this.isolatePackCache = other.isolatePackCache;
        this.blockLocalPackUrls = other.blockLocalPackUrls;
        this.stripModShaders = other.stripModShaders;
        this.translationProtection = other.translationProtection;
        this.fakeDefaultKeybinds = other.fakeDefaultKeybinds;
        this.meteorFix = other.meteorFix;
        this.packStripMode = other.packStripMode;
        this.showAlerts = other.showAlerts;
        this.showToasts = other.showToasts;
        this.logDetections = other.logDetections;
        this.debugAlerts = other.debugAlerts;
        this.debugCommand = other.debugCommand;
        this.signingMode = other.signingMode;
        this.disableTelemetry = other.disableTelemetry;
        this.bypassNameBan = other.bypassNameBan;
        this.allowAllBlockedServers = other.allowAllBlockedServers;
        this.customDomains = new HashSet<>(other.customDomains);
        this.packetRateLimitEnabled = other.packetRateLimitEnabled;
        this.maxPacketsPerSecond = other.maxPacketsPerSecond;
        this.packetBurstSize = other.packetBurstSize;
        this.channelRateLimitEnabled = other.channelRateLimitEnabled;
        this.maxPacketsPerChannel = other.maxPacketsPerChannel;
        this.adaptiveRateLimitEnabled = other.adaptiveRateLimitEnabled;
        this.maxPacketBytes = other.maxPacketBytes;
        this.abuseBlockingEnabled = other.abuseBlockingEnabled;
        this.stripServerPackFonts = other.stripServerPackFonts;
        this.profilesEnabled = other.profilesEnabled;
        this.rulesEnabled = other.rulesEnabled;
        this.onboardingDone = other.onboardingDone;
        this.tokenWarningShown = other.tokenWarningShown;
        this.reduceMotion = other.reduceMotion;
        this.configBackupsEnabled = other.configBackupsEnabled;
        this.buttonX = other.buttonX;
        this.buttonY = other.buttonY;
        this.alertHintShown = other.alertHintShown;
        this.whitelistMode = other.whitelistMode;
        this.previousWhitelistMode = other.previousWhitelistMode;
        this.whitelistedMods = new HashSet<>(other.whitelistedMods);
    }
}
