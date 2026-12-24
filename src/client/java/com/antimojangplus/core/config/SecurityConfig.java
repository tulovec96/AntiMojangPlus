package com.antimojangplus.core.config;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.permissions.ModRegistry;
import com.antimojangplus.server_access.DomainAllowlist;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Main configuration manager for AntiMojangPlus mod.
 * Handles loading, saving, and validating configuration settings.
 * Uses thread-safe singleton pattern with double-checked locking.
 */
public class SecurityConfig {

    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("antimojangplus.json");

    public static final boolean EXPLOIT_PREVENTER_LOADED =
        FabricLoader.getInstance().isModLoaded("exploitpreventer");

    // Chat signing and telemetry blocking overlap with dedicated mods. When one is
    // present AntiMojangPlus stands down on the shared feature (greys the control out) rather
    // than double-stripping signatures / double-disabling telemetry. Unlike EP this is
    // per-feature: No Chat Reports only covers signing; No Prying Eyes covers both.
    public static final boolean NO_CHAT_REPORTS_LOADED =
        FabricLoader.getInstance().isModLoaded("nochatreports");
    public static final boolean NO_PRYING_EYES_LOADED =
        FabricLoader.getInstance().isModLoaded("nopryingeyes");

    /** Chat signing is handled by an external mod (No Chat Reports or No Prying Eyes). */
    public static final boolean CHAT_SIGNING_MANAGED_EXTERNALLY =
        NO_CHAT_REPORTS_LOADED || NO_PRYING_EYES_LOADED;

    /** Telemetry blocking is handled by an external mod (No Chat Reports or No Prying Eyes). */
    public static final boolean TELEMETRY_MANAGED_EXTERNALLY =
        NO_CHAT_REPORTS_LOADED || NO_PRYING_EYES_LOADED;

    // Per-MC-version feature gate: DownloadQueue + multi-pack stacking arrived 1.20.3.
    // 1.20.1/1.20.2 isolate the pack cache via LegacyDownloadedPackSourceMixin instead.
    //? if >=1.20.3 {
    public static final boolean MC_VERSION_HAS_MULTI_PACK = true;
    //?} else {
    /*public static final boolean MC_VERSION_HAS_MULTI_PACK = false;
    *///?}

    // Block Local URLs: 1.20.1's HttpUtil lambda targeting was unreliable in practice; off there.
    //? if >=1.20.2 {
    public static final boolean MC_VERSION_HAS_BLOCK_LOCAL_URLS = true;
    //?} else {
    /*public static final boolean MC_VERSION_HAS_BLOCK_LOCAL_URLS = false;
    *///?}

    private static volatile SecurityConfig INSTANCE;
    private static final Object LOCK = new Object();

    private SecuritySettings settings = new SecuritySettings();
    private volatile String currentServer = null;

    private SecurityConfig() {
        load();
        if (EXPLOIT_PREVENTER_LOADED) {
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] ExploitPreventer detected - compatibility mode active."
            );
        }
        if (NO_CHAT_REPORTS_LOADED) {
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] No Chat Reports detected - deferring chat signing and telemetry to it."
            );
        }
        if (NO_PRYING_EYES_LOADED) {
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] No Prying Eyes detected - deferring chat signing and telemetry to it."
            );
        }
    }

    /** Display name of the mod managing chat signing, or {@code null} if AntiMojangPlus manages it. */
    public static String chatSigningManagerName() {
        if (NO_CHAT_REPORTS_LOADED) return "No Chat Reports";
        if (NO_PRYING_EYES_LOADED) return "No Prying Eyes";
        return null;
    }

    /** Display name of the mod managing telemetry, or {@code null} if AntiMojangPlus manages it. */
    public static String telemetryManagerName() {
        if (NO_CHAT_REPORTS_LOADED) return "No Chat Reports";
        if (NO_PRYING_EYES_LOADED) return "No Prying Eyes";
        return null;
    }

    public static SecurityConfig getInstance() {
        if (INSTANCE == null) {
            synchronized (LOCK) {
                if (INSTANCE == null) {
                    INSTANCE = new SecurityConfig();
                }
            }
        }
        return INSTANCE;
    }

    public void load() {
        if (!Files.exists(CONFIG_PATH)) {
            AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Creating default config");
            save();
            return;
        }

        try {
            String content = Files.readString(CONFIG_PATH);
            if (content == null || content.trim().isEmpty()) {
                AntiMojangPlus.LOGGER.warn(
                    "[AntiMojangPlus] Config file is empty, using defaults"
                );
                settings = new SecuritySettings();
                save();
                return;
            }

            JsonObject json = JsonParser.parseString(content).getAsJsonObject();

            if (json.has("settings")) {
                settings = SecuritySettings.fromJson(
                    json.getAsJsonObject("settings")
                );
            } else if (json.has("defaultSettings")) {
                settings = SecuritySettings.fromJson(
                    json.getAsJsonObject("defaultSettings")
                );
            }

            if (!validateAndCorrectSettings(settings)) {
                AntiMojangPlus.LOGGER.warn(
                    "[AntiMojangPlus] Config validation failed, resetting to defaults"
                );
                settings = new SecuritySettings();
                save();
                return;
            }

            applySecurityState();
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] Loaded config - spoofAsVanilla: {}",
                settings.isSpoofAsVanilla()
            );
        } catch (IOException e) {
            AntiMojangPlus.LOGGER.error(
                "[AntiMojangPlus] Failed to read config file: {}",
                e.getMessage()
            );
            settings = new SecuritySettings();
            save();
        } catch (
            com.google.gson.JsonSyntaxException
            | IllegalStateException e
        ) {
            AntiMojangPlus.LOGGER.error(
                "[AntiMojangPlus] Invalid JSON in config file: {}",
                e.getMessage()
            );
            settings = new SecuritySettings();
            save();
        }
    }

    /**
     * Validates and auto-corrects settings if necessary.
     * This method modifies invalid settings to valid defaults.
     *
     * @param settings The settings to validate
     * @return true if settings were valid or have been corrected, false if settings is null
     */
    private boolean validateAndCorrectSettings(SecuritySettings settings) {
        if (settings == null) {
            AntiMojangPlus.LOGGER.error("[AntiMojangPlus] Validation failed: settings is null");
            return false;
        }

        boolean modified = false;

        if (settings.getSigningMode() == null) {
            AntiMojangPlus.LOGGER.warn(
                "[AntiMojangPlus] Invalid signing mode, resetting to SIGN"
            );
            settings.setSigningMode(SecuritySettings.SigningMode.SIGN);
            modified = true;
        }

        if (settings.getWhitelistMode() == null) {
            AntiMojangPlus.LOGGER.warn(
                "[AntiMojangPlus] Invalid whitelist mode, resetting to AUTO"
            );
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.AUTO);
            modified = true;
        }

        // Spoof-as-vanilla is the master mode: it implies "block ALL custom payloads",
        // so an active whitelist (Auto/Custom) would be moot. Force the whitelist to
        // OFF (block all) whenever spoofAsVanilla is on. setSpoofAsVanilla normally
        // handles the swap, but hand-edited configs can still land here inconsistent.
        if (settings.isSpoofAsVanilla() && settings.getWhitelistMode() != SecuritySettings.WhitelistMode.OFF) {
            AntiMojangPlus.LOGGER.warn(
                "[AntiMojangPlus] active whitelist incompatible with spoofAsVanilla; forcing whitelist OFF (block all)"
            );
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.OFF);
            modified = true;
        }

        // Block-All is no longer user-selectable: when spoof-vanilla is off, migrate
        // any leftover OFF mode (from older configs that exposed it as a tri-state)
        // back to AUTO so the user isn't stuck in an unreachable state.
        if (!settings.isSpoofAsVanilla() && settings.getWhitelistMode() == SecuritySettings.WhitelistMode.OFF) {
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] Migrating legacy whitelist OFF (block all) to AUTO — option is no longer user-selectable"
            );
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.AUTO);
            modified = true;
        }

        if (settings.getMaxPacketsPerSecond() < 100 || settings.getMaxPacketsPerSecond() > 1_000_000) {
            settings.setMaxPacketsPerSecond(10_000);
            modified = true;
        }

        java.util.Set<String> cleanedDomains = new java.util.LinkedHashSet<>();
        for (String raw : settings.getCustomDomains()) {
            if (cleanedDomains.size() >= DomainAllowlist.MAX_CUSTOM_ENTRIES) break;
            String canonical = DomainAllowlist.canonicalPattern(raw);
            if (canonical != null && !DomainAllowlist.isBuiltIn(canonical)) cleanedDomains.add(canonical);
        }
        if (!cleanedDomains.equals(settings.getCustomDomains())) {
            settings.setCustomDomains(cleanedDomains);
            modified = true;
        }

        if (modified) {
            save();
        }

        return true;
    }

    /** Applies persisted settings to the central security modules and domain allowlist. */
    private void applySecurityState() {
        DomainAllowlist.setCustomDomains(settings.getCustomDomains());
        SecurityManager manager = SecurityManager.getInstance();
        manager.setAbuseBlockingEnabled(settings.isAbuseBlockingEnabled());
        manager.setModuleEnabled(SecurityModule.TRANSLATION_KEY_PROTECTION, settings.isTranslationProtectionEnabled());
        manager.setModuleEnabled(SecurityModule.LOCAL_HTTP_REQUEST_BLOCK, settings.isBlockLocalPackUrls());
        manager.setModuleEnabled(SecurityModule.PACK_CACHE_ISOLATION, settings.isIsolatePackCache());
        manager.setModuleEnabled(SecurityModule.SHADER_OVERRIDE_STRIP, settings.isStripModShaders());
        manager.setModuleEnabled(SecurityModule.METEOR_FIX, settings.isMeteorFix());
        manager.setModuleEnabled(SecurityModule.BRAND_SPOOFING, settings.isSpoofAsVanilla());
        manager.setModuleEnabled(SecurityModule.CHANNEL_SPOOFING, true);
        manager.setModuleEnabled(SecurityModule.KNOWN_PACK_FILTERING, true);
        manager.setModuleEnabled(SecurityModule.PACKET_RATE_LIMIT, settings.isPacketRateLimitEnabled());
        manager.setModuleEnabled(SecurityModule.CHANNEL_VALIDATION, true);
        manager.setModuleEnabled(SecurityModule.CHAT_SIGNING_CONTROL, true);
        manager.setModuleEnabled(SecurityModule.TELEMETRY_BLOCKING, true);
        manager.setModuleEnabled(SecurityModule.NAME_BAN_BYPASS, settings.isBypassNameBan());
        manager.setModuleEnabled(SecurityModule.SERVER_DOMAIN_ALLOWLIST, true);
        manager.setModuleEnabled(SecurityModule.ACCOUNT_SESSION_GUARD, true);
    }

    public void save() {
        try {
            JsonObject json = new JsonObject();
            json.add("settings", settings.toJson());

            Files.createDirectories(CONFIG_PATH.getParent());

            Path tempFile = CONFIG_PATH.resolveSibling(
                CONFIG_PATH.getFileName() + ".tmp"
            );
            Files.writeString(tempFile, GSON.toJson(json));
            try {
                Files.move(
                    tempFile,
                    CONFIG_PATH,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE
                );
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(
                    tempFile,
                    CONFIG_PATH,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
            }
        } catch (IOException e) {
            AntiMojangPlus.LOGGER.error(
                "[AntiMojangPlus] Failed to save config to {}: {}",
                CONFIG_PATH,
                e.getMessage()
            );
        }
        applySecurityState();
        // Null-guard avoids constructor's save→getInstance recursion; AntiMojangPlusClient seeds the first build.
        if (INSTANCE != null) {
            ModRegistry.rebuildDependencyClosure();
        }
    }

    public boolean isPacketRateLimitEnabled() {
        return settings.isPacketRateLimitEnabled();
    }

    public int getMaxPacketsPerSecond() {
        return settings.getMaxPacketsPerSecond();
    }

    public boolean isBypassNameBan() {
        return settings.isBypassNameBan();
    }

    /** When true, the blocked-server check lets every server through. */
    public boolean isAllowAllBlockedServers() {
        return settings.isAllowAllBlockedServers();
    }

    public boolean isAbuseBlockingEnabled() {
        return settings.isAbuseBlockingEnabled();
    }

    public SecuritySettings getSettings() {
        return settings;
    }

    public void setCurrentServer(String server) {
        this.currentServer = normalizeAddress(server);
    }

    public String getCurrentServer() {
        return currentServer;
    }

    // Identity protection
    /**
     * Whether the brand string should be overridden to "vanilla". Only true when
     * the user opted in via the UI toggle and ExploitPreventer isn't loaded.
     */
    public boolean shouldSpoofBrand() {
        return !EXPLOIT_PREVENTER_LOADED && settings.isSpoofAsVanilla();
    }

    /**
     * Whether channel spoofing/filtering should be active. Independent of brand —
     * channel filtering happens whenever AntiMojangPlus is in charge (i.e., EP not loaded).
     * The filter mode (block-all vs whitelist) is chosen by isVanillaMode/
     * isFabricMode in SecuritySettings, which read directly from spoofAsVanilla.
     */
    public boolean shouldSpoofChannels() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    /** Same EP gate as {@link #shouldSpoofChannels()} — kept distinct so the two can diverge without churn. */
    public boolean shouldSpoofKnownPacks() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    public String getEffectiveBrand() {
        return settings.getEffectiveBrand();
    }

    // Resource pack protection
    public boolean shouldIsolatePackCache() {
        return !EXPLOIT_PREVENTER_LOADED && settings.isIsolatePackCache();
    }

    public boolean shouldBlockLocalPackUrls() {
        return !EXPLOIT_PREVENTER_LOADED && settings.isBlockLocalPackUrls();
    }

    /** Per-mod shader strip. Not EP-gated — EP lacks this defense, so AntiMojangPlus keeps it active under EP. */
    public boolean shouldStripModShaders() {
        return settings.isStripModShaders();
    }

    /** True when any server-pack wrapping feature is active (whole-pack strip or per-mod shader strip). */
    public boolean shouldWrapServerPacks() {
        return shouldStripPack() || shouldStripModShaders();
    }

    // Key resolution protection
    public boolean isTranslationProtectionEnabled() {
        return (
            !EXPLOIT_PREVENTER_LOADED &&
            settings.isTranslationProtectionEnabled()
        );
    }

    public boolean isMeteorFix() {
        return settings.isMeteorFix();
    }

    // Bypass Server Pack Requirement
    public SecuritySettings.StripMode getPackStripMode() {
        return settings.getPackStripMode();
    }

    public boolean shouldStripPack() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    /** The consent overlay prompt should show for an incoming push. */
    public boolean shouldShowPackOverlay() {
        return (
            !EXPLOIT_PREVENTER_LOADED &&
            settings.getPackStripMode() == SecuritySettings.StripMode.ASK
        );
    }

    // Alerts and logging
    public boolean shouldShowAlerts() {
        return settings.isShowAlerts();
    }

    public boolean shouldShowToasts() {
        return settings.isShowToasts();
    }

    public boolean isLogDetections() {
        return settings.isLogDetections();
    }

    public boolean isDebugAlerts() {
        return settings.isDebugAlerts();
    }

    // Chat signing
    public SecuritySettings.SigningMode getSigningMode() {
        return settings.getSigningMode();
    }

    public boolean shouldNotSign() {
        return !CHAT_SIGNING_MANAGED_EXTERNALLY && settings.shouldNotSign();
    }

    // Privacy
    public boolean shouldDisableTelemetry() {
        return !TELEMETRY_MANAGED_EXTERNALLY && settings.isDisableTelemetry();
    }

    /**
     * Normalizes a server address by converting to lowercase and removing default port.
     * @param address The server address to normalize
     * @return Normalized address or "unknown" if null
     */
    public static String normalizeAddress(String address) {
        if (address == null) return "unknown";
        String normalized = address.toLowerCase().trim();
        if (normalized.endsWith(":25565")) {
            normalized = normalized.substring(0, normalized.length() - 6);
        }
        return normalized;
    }
}
