package com.antimojangplus.core.config;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.policy.ConfigBackups;
import com.antimojangplus.core.policy.ConfigDiff;
import com.antimojangplus.core.policy.LocalRules;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.policy.ServerProfile;
import com.antimojangplus.core.policy.ServerProfiles;
import com.antimojangplus.core.policy.SettingsPresets;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.permissions.ModRegistry;
import com.antimojangplus.server_access.DomainAllowlist;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;

/**
 * Main configuration manager for AntiMojangPlus.
 *
 * <p>The persisted model is {@link #settings}; runtime guards read
 * {@link #getEffectiveSettings()} which adds an active per-server profile on top.
 * A volatile {@link SettingsSnapshot} gives packet threads an immutable view.</p>
 */
public class SecurityConfig {

    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("antimojangplus.json");
    private static final Path RULES_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("antimojangplus-rules.json");

    public static final boolean EXPLOIT_PREVENTER_LOADED =
        FabricLoader.getInstance().isModLoaded("exploitpreventer");

    public static final boolean NO_CHAT_REPORTS_LOADED =
        FabricLoader.getInstance().isModLoaded("nochatreports");
    public static final boolean NO_PRYING_EYES_LOADED =
        FabricLoader.getInstance().isModLoaded("nopryingeyes");

    public static final boolean CHAT_SIGNING_MANAGED_EXTERNALLY =
        NO_CHAT_REPORTS_LOADED || NO_PRYING_EYES_LOADED;
    public static final boolean TELEMETRY_MANAGED_EXTERNALLY =
        NO_CHAT_REPORTS_LOADED || NO_PRYING_EYES_LOADED;

    //? if >=1.20.3 {
    public static final boolean MC_VERSION_HAS_MULTI_PACK = true;
    //?} else {
    /*public static final boolean MC_VERSION_HAS_MULTI_PACK = false;
    *///?}

    //? if >=1.20.2 {
    public static final boolean MC_VERSION_HAS_BLOCK_LOCAL_URLS = true;
    //?} else {
    /*public static final boolean MC_VERSION_HAS_BLOCK_LOCAL_URLS = false;
    *///?}

    private static volatile SecurityConfig INSTANCE;
    private static final Object LOCK = new Object();

    private SecuritySettings settings = new SecuritySettings();
    private volatile SecuritySettings effective = new SecuritySettings();
    private volatile SettingsSnapshot snapshot = SettingsSnapshot.DEFAULTS;
    private ServerProfiles profiles = new ServerProfiles();
    private volatile LocalRules localRules = LocalRules.empty();
    private volatile String currentServer = null;
    private volatile String activeProfileName = null;
    private volatile JsonObject lastSavedSettings = new JsonObject();
    private volatile java.util.List<String> lastLoadNotes = java.util.List.of();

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

    public static String chatSigningManagerName() {
        if (NO_CHAT_REPORTS_LOADED) return "No Chat Reports";
        if (NO_PRYING_EYES_LOADED) return "No Prying Eyes";
        return null;
    }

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

    public static Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static Path getConfigPath() {
        return CONFIG_PATH;
    }

    public static Path getRulesPath() {
        return RULES_PATH;
    }

    public void load() {
        if (!Files.exists(CONFIG_PATH)) {
            AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Creating default config");
            settings = new SecuritySettings();
            effective = new SecuritySettings();
            profiles = new ServerProfiles();
            snapshot = SettingsSnapshot.from(effective);
            save();
            return;
        }

        try {
            long size = Files.size(CONFIG_PATH);
            if (size > PolicyLimits.MAX_CONFIG_BYTES) {
                throw new IOException("config file exceeds " + PolicyLimits.MAX_CONFIG_BYTES + " bytes");
            }
            String content = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            ConfigCodec.Parsed parsed = ConfigCodec.parse(content);
            settings = parsed.settings;
            profiles = parsed.profiles;
            lastLoadNotes = parsed.notes;
            recomputeEffective();
            loadRules();
            applySecurityState();
            lastSavedSettings = ConfigDiff.copy(settings.toJson());
            if (parsed.changed()) {
                AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Config migrated/corrected: {}", parsed.notes);
                save();
            }
            AntiMojangPlus.LOGGER.info(
                "[AntiMojangPlus] Loaded config schema v{} - spoofAsVanilla: {}, profiles: {}",
                ConfigCodec.SCHEMA_VERSION, settings.isSpoofAsVanilla(), profiles.size()
            );
        } catch (IOException | RuntimeException | ConfigCodec.ConfigFormatException e) {
            AntiMojangPlus.LOGGER.error(
                "[AntiMojangPlus] Invalid config ({}), keeping a copy and using defaults",
                e.getMessage()
            );
            quarantineInvalidConfig();
            settings = new SecuritySettings();
            effective = new SecuritySettings();
            profiles = new ServerProfiles();
            localRules = LocalRules.empty();
            snapshot = SettingsSnapshot.from(effective);
            lastSavedSettings = ConfigDiff.copy(settings.toJson());
            save();
        }
    }

    private void quarantineInvalidConfig() {
        try {
            Path copy = CONFIG_PATH.resolveSibling(
                    CONFIG_PATH.getFileName() + ".invalid-" + Instant.now().toEpochMilli());
            Files.copy(CONFIG_PATH, copy, StandardCopyOption.REPLACE_EXISTING);
            AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Saved invalid config copy to {}", copy.getFileName());
        } catch (IOException | RuntimeException ignored) {
        }
    }

    private void loadRules() {
        localRules = LocalRules.empty();
        if (!settings.isRulesEnabled()) return;
        if (!Files.exists(RULES_PATH)) {
            AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Local rules enabled but {} is missing", RULES_PATH.getFileName());
            return;
        }
        try {
            if (Files.size(RULES_PATH) > PolicyLimits.MAX_CONFIG_BYTES) {
                throw new IOException("rules file too large");
            }
            String content = Files.readString(RULES_PATH, StandardCharsets.UTF_8);
            localRules = LocalRules.parse(content);
            AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Loaded {} local rules", localRules.all().size());
        } catch (IOException | RuntimeException | LocalRules.RuleParseException e) {
            AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Local rules ignored: {}", e.getMessage());
            localRules = LocalRules.empty();
        }
    }

    private void recomputeEffective() {
        SecuritySettings copy = new SecuritySettings();
        copy.copyFrom(settings);
        if (settings.isProfilesEnabled() && currentServer != null) {
            ServerProfile profile = profiles.findByHost(currentServer);
            if (profile != null) {
                profile.applyTo(copy);
                activeProfileName = profile.getName();
            } else {
                activeProfileName = null;
            }
        } else {
            activeProfileName = null;
        }
        effective = copy;
        snapshot = SettingsSnapshot.from(copy);
    }

    private void applySecurityState() {
        DomainAllowlist.setCustomDomains(effective.getCustomDomains());
        SecurityManager manager = SecurityManager.getInstance();
        manager.setAbuseBlockingEnabled(effective.isAbuseBlockingEnabled());
        manager.setModuleEnabled(SecurityModule.TRANSLATION_KEY_PROTECTION, effective.isTranslationProtectionEnabled());
        manager.setModuleEnabled(SecurityModule.LOCAL_HTTP_REQUEST_BLOCK, effective.isBlockLocalPackUrls());
        manager.setModuleEnabled(SecurityModule.PACK_CACHE_ISOLATION, effective.isIsolatePackCache());
        manager.setModuleEnabled(SecurityModule.SHADER_OVERRIDE_STRIP, effective.isStripModShaders());
        manager.setModuleEnabled(SecurityModule.METEOR_FIX, effective.isMeteorFix());
        manager.setModuleEnabled(SecurityModule.BRAND_SPOOFING, effective.isSpoofAsVanilla());
        manager.setModuleEnabled(SecurityModule.CHANNEL_SPOOFING, true);
        manager.setModuleEnabled(SecurityModule.KNOWN_PACK_FILTERING, true);
        manager.setModuleEnabled(SecurityModule.PACKET_RATE_LIMIT, effective.isPacketRateLimitEnabled());
        manager.setModuleEnabled(SecurityModule.CHANNEL_VALIDATION, true);
        manager.setModuleEnabled(SecurityModule.CHAT_SIGNING_CONTROL, true);
        manager.setModuleEnabled(SecurityModule.TELEMETRY_BLOCKING, true);
        manager.setModuleEnabled(SecurityModule.NAME_BAN_BYPASS, effective.isBypassNameBan());
        manager.setModuleEnabled(SecurityModule.SERVER_DOMAIN_ALLOWLIST, true);
        manager.setModuleEnabled(SecurityModule.ACCOUNT_SESSION_GUARD, true);
    }

    public void save() {
        if (settings == null) settings = new SecuritySettings();
        if (profiles == null) profiles = new ServerProfiles();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            if (settings.isConfigBackupsEnabled() && Files.exists(CONFIG_PATH)) {
                ConfigBackups.backup(CONFIG_PATH, PolicyLimits.MAX_BACKUPS, PolicyLimits.MAX_BACKUP_BYTES);
            }
            String json = ConfigCodec.serialize(settings, profiles);
            Path tempFile = CONFIG_PATH.resolveSibling(CONFIG_PATH.getFileName() + ".tmp");
            Files.writeString(tempFile, json, StandardCharsets.UTF_8);
            try {
                Files.move(tempFile, CONFIG_PATH,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, CONFIG_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
            lastSavedSettings = ConfigDiff.copy(settings.toJson());
        } catch (IOException e) {
            AntiMojangPlus.LOGGER.error(
                "[AntiMojangPlus] Failed to save config to {}: {}",
                CONFIG_PATH, e.getMessage()
            );
        }
        if (settings.isRulesEnabled()) {
            loadRules();
        } else {
            localRules = LocalRules.empty();
        }
        recomputeEffective();
        applySecurityState();
        if (INSTANCE != null) {
            ModRegistry.rebuildDependencyClosure();
        }
    }

    /** Re-read the file without replacing the current settings on error (CFG-12). */
    public boolean reloadFromDisk() {
        try {
            if (!Files.exists(CONFIG_PATH)) return false;
            if (Files.size(CONFIG_PATH) > PolicyLimits.MAX_CONFIG_BYTES) return false;
            ConfigCodec.Parsed parsed = ConfigCodec.parse(Files.readString(CONFIG_PATH, StandardCharsets.UTF_8));
            settings = parsed.settings;
            profiles = parsed.profiles;
            lastLoadNotes = parsed.notes;
            loadRules();
            recomputeEffective();
            applySecurityState();
            lastSavedSettings = ConfigDiff.copy(settings.toJson());
            if (parsed.changed()) save();
            return true;
        } catch (IOException | RuntimeException | ConfigCodec.ConfigFormatException e) {
            AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Config reload failed: {}", e.getMessage());
            return false;
        }
    }

    public String exportConfig() {
        return ConfigCodec.serialize(settings, profiles);
    }

    public static final class ImportResult {
        public final boolean ok;
        public final String message;
        public final int changed;

        ImportResult(boolean ok, String message, int changed) {
            this.ok = ok;
            this.message = message;
            this.changed = changed;
        }
    }

    /** Parse, validate and apply a config document atomically (CFG-06). */
    public ImportResult importConfig(String content) {
        try {
            ConfigCodec.Parsed parsed = ConfigCodec.parse(content);
            int changed = ConfigCodec.changedSettings(settings, parsed.settings).size();
            settings = parsed.settings;
            profiles = parsed.profiles;
            loadRules();
            recomputeEffective();
            save();
            return new ImportResult(true, "imported", changed);
        } catch (ConfigCodec.ConfigFormatException | RuntimeException e) {
            return new ImportResult(false, e.getMessage(), 0);
        }
    }

    public boolean restoreLatestBackup() {
        java.util.Optional<Path> latest = ConfigBackups.latest(CONFIG_PATH);
        if (latest.isEmpty()) return false;
        if (!ConfigBackups.restore(CONFIG_PATH, latest.get())) return false;
        load();
        return true;
    }

    public boolean backupNow() {
        return ConfigBackups.backup(CONFIG_PATH, PolicyLimits.MAX_BACKUPS, PolicyLimits.MAX_BACKUP_BYTES);
    }

    public void applyPreset(SettingsPresets.Preset preset) {
        SettingsPresets.apply(preset, settings);
        save();
    }

    public java.util.List<String> recentlyChanged() {
        return ConfigDiff.changedKeys(lastSavedSettings, settings.toJson());
    }

    public java.util.List<String> getLastLoadNotes() {
        return lastLoadNotes;
    }

    public SettingsSnapshot getSnapshot() {
        return snapshot;
    }

    public ServerProfiles getProfiles() {
        return profiles;
    }

    public LocalRules getLocalRules() {
        return localRules;
    }

    public String getActiveProfileName() {
        return activeProfileName;
    }

    public boolean isProfileActive() {
        return activeProfileName != null;
    }

    public boolean isChannelDeniedByProfile(String channelId) {
        ServerProfile profile = activeProfileName == null ? null : profiles.get(activeProfileName);
        return profile != null && channelId != null && profile.getChannelDenylist().contains(channelId);
    }

    public boolean isChannelAllowedByProfile(String channelId) {
        ServerProfile profile = activeProfileName == null ? null : profiles.get(activeProfileName);
        return profile != null && channelId != null && profile.getChannelAllowlist().contains(channelId);
    }

    public boolean saveProfileForCurrentServer(String name) {
        if (currentServer == null || currentServer.isEmpty()) return false;
        String match = currentServer;
        ServerProfile profile = ServerProfile.fromSettings(name, match, settings);
        if (!profiles.put(profile)) return false;
        save();
        recomputeEffective();
        applySecurityState();
        return true;
    }

    public boolean deleteProfile(String name) {
        if (!profiles.remove(name)) return false;
        if (name.equals(activeProfileName)) {
            recomputeEffective();
            applySecurityState();
        }
        save();
        return true;
    }

    public boolean copyProfile(String name, String newName) {
        if (profiles.copy(name, newName) == null) return false;
        save();
        return true;
    }

    public boolean isPacketRateLimitEnabled() {
        return effective.isPacketRateLimitEnabled();
    }

    public int getMaxPacketsPerSecond() {
        return effective.getMaxPacketsPerSecond();
    }

    public boolean isBypassNameBan() {
        return effective.isBypassNameBan();
    }

    /** When true, the blocked-server check lets every server through. */
    public boolean isAllowAllBlockedServers() {
        return effective.isAllowAllBlockedServers();
    }

    public boolean isAbuseBlockingEnabled() {
        return effective.isAbuseBlockingEnabled();
    }

    /** Persisted base settings, edited by the settings screen. */
    public SecuritySettings getSettings() {
        return settings;
    }

    /** Base settings plus the active per-server profile; used by runtime guards. */
    public SecuritySettings getEffectiveSettings() {
        return effective;
    }

    public void setCurrentServer(String server) {
        this.currentServer = normalizeAddress(server);
        recomputeEffective();
        applySecurityState();
    }

    public String getCurrentServer() {
        return currentServer;
    }

    public boolean shouldSpoofBrand() {
        return !EXPLOIT_PREVENTER_LOADED && effective.isSpoofAsVanilla();
    }

    public boolean shouldSpoofChannels() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    public boolean shouldSpoofKnownPacks() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    public String getEffectiveBrand() {
        return effective.getEffectiveBrand();
    }

    public boolean shouldIsolatePackCache() {
        return !EXPLOIT_PREVENTER_LOADED && effective.isIsolatePackCache();
    }

    public boolean shouldBlockLocalPackUrls() {
        return !EXPLOIT_PREVENTER_LOADED && effective.isBlockLocalPackUrls();
    }

    public boolean shouldStripModShaders() {
        return effective.isStripModShaders();
    }

    public boolean shouldStripServerPackFonts() {
        return effective.isStripServerPackFonts();
    }

    public boolean shouldWrapServerPacks() {
        return shouldStripPack() || shouldStripModShaders() || shouldStripServerPackFonts();
    }

    public boolean isTranslationProtectionEnabled() {
        return !EXPLOIT_PREVENTER_LOADED && effective.isTranslationProtectionEnabled();
    }

    public boolean isMeteorFix() {
        return effective.isMeteorFix();
    }

    public SecuritySettings.StripMode getPackStripMode() {
        return effective.getPackStripMode();
    }

    public boolean shouldStripPack() {
        return !EXPLOIT_PREVENTER_LOADED;
    }

    public boolean shouldShowPackOverlay() {
        return !EXPLOIT_PREVENTER_LOADED
                && effective.getPackStripMode() == SecuritySettings.StripMode.ASK;
    }

    public boolean shouldShowAlerts() {
        return effective.isShowAlerts();
    }

    public boolean shouldShowToasts() {
        return effective.isShowToasts();
    }

    public boolean isLogDetections() {
        return effective.isLogDetections();
    }

    public boolean isDebugAlerts() {
        return effective.isDebugAlerts();
    }

    public SecuritySettings.SigningMode getSigningMode() {
        return effective.getSigningMode();
    }

    public boolean shouldNotSign() {
        return !CHAT_SIGNING_MANAGED_EXTERNALLY && effective.shouldNotSign();
    }

    public boolean shouldDisableTelemetry() {
        return !TELEMETRY_MANAGED_EXTERNALLY && effective.isDisableTelemetry();
    }

    public static String normalizeAddress(String address) {
        if (address == null) return "unknown";
        String normalized = address.toLowerCase().trim();
        if (normalized.endsWith(":25565")) {
            normalized = normalized.substring(0, normalized.length() - 6);
        }
        return normalized;
    }
}
