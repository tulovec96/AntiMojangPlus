package com.antimojangplus.core.config;

import com.antimojangplus.core.policy.ConfigDiff;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.policy.ServerProfiles;
import com.antimojangplus.server_access.DomainAllowlist;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure config codec: schema version, migrations, validation, clamping and
 * serialization (CFG-01, CFG-02, TEST-01). No Minecraft or Fabric dependency,
 * so the standalone tests can exercise every key.
 */
public final class ConfigCodec {

    public static final int SCHEMA_VERSION = PolicyLimits.CONFIG_SCHEMA_VERSION;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigCodec() {}

    public static final class ConfigFormatException extends Exception {
        public ConfigFormatException(String message) {
            super(message);
        }
    }

    public static final class Parsed {
        public final SecuritySettings settings;
        public final ServerProfiles profiles;
        public final int schemaVersion;
        public final boolean migrated;
        public final boolean corrected;
        public final List<String> notes;

        Parsed(SecuritySettings settings, ServerProfiles profiles, int schemaVersion,
                boolean migrated, boolean corrected, List<String> notes) {
            this.settings = settings;
            this.profiles = profiles;
            this.schemaVersion = schemaVersion;
            this.migrated = migrated;
            this.corrected = corrected;
            this.notes = notes;
        }

        public boolean changed() {
            return migrated || corrected;
        }
    }

    public static Parsed parse(String content) throws ConfigFormatException {
        if (content == null || content.trim().isEmpty()) {
            throw new ConfigFormatException("empty config");
        }
        if (content.length() > PolicyLimits.MAX_CONFIG_BYTES) {
            throw new ConfigFormatException("config too large");
        }
        JsonObject root;
        try {
            JsonElement element = JsonParser.parseString(content);
            if (!element.isJsonObject()) throw new ConfigFormatException("root must be an object");
            root = element.getAsJsonObject();
        } catch (ConfigFormatException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ConfigFormatException("invalid JSON");
        }

        List<String> notes = new ArrayList<>();
        boolean migrated = false;
        int version;
        if (!root.has("schemaVersion")) {
            version = 1;
        } else if (!root.get("schemaVersion").isJsonPrimitive()
                || !root.getAsJsonPrimitive("schemaVersion").isNumber()) {
            throw new ConfigFormatException("invalid schemaVersion");
        } else {
            try {
                version = root.get("schemaVersion").getAsInt();
            } catch (RuntimeException e) {
                throw new ConfigFormatException("invalid schemaVersion");
            }
        }
        if (version > SCHEMA_VERSION) {
            throw new ConfigFormatException("unsupported future schemaVersion " + version);
        }
        if (version < SCHEMA_VERSION) {
            migrate(root, version, notes);
            migrated = true;
        }

        JsonObject settingsJson = null;
        if (root.has("settings")) {
            if (!root.get("settings").isJsonObject()) throw new ConfigFormatException("settings must be an object");
            settingsJson = root.getAsJsonObject("settings");
        } else if (root.has("defaultSettings")) {
            if (!root.get("defaultSettings").isJsonObject()) throw new ConfigFormatException("defaultSettings must be an object");
            settingsJson = root.getAsJsonObject("defaultSettings");
            migrated = true;
            notes.add("moved defaultSettings to settings");
        }
        if (settingsJson == null) settingsJson = new JsonObject();

        if (settingsJson.has("skippedUpdateVersion") || settingsJson.has("tamperWarningDismissed")) {
            settingsJson.remove("skippedUpdateVersion");
            settingsJson.remove("tamperWarningDismissed");
            migrated = true;
            notes.add("removed dead update/tamper fields");
        }

        SecuritySettings settings;
        try {
            settings = SecuritySettings.fromJson(settingsJson);
        } catch (RuntimeException e) {
            throw new ConfigFormatException("invalid setting value: " + e.getClass().getSimpleName());
        }
        if (settings == null) throw new ConfigFormatException("missing settings");

        ServerProfiles profiles = ServerProfiles.fromJson(root.get("profiles"));
        boolean corrected = validateAndCorrect(settings);
        return new Parsed(settings, profiles, SCHEMA_VERSION, migrated, corrected, notes);
    }

    private static void migrate(JsonObject root, int fromVersion, List<String> notes) {
        if (fromVersion < 2) {
            root.addProperty("schemaVersion", SCHEMA_VERSION);
            notes.add("migrated schema v" + fromVersion + " to v" + SCHEMA_VERSION);
        } else {
            root.addProperty("schemaVersion", SCHEMA_VERSION);
        }
    }

    /** Clamp values and fix incoherent combinations. Returns true when anything changed. */
    public static boolean validateAndCorrect(SecuritySettings settings) {
        if (settings == null) return false;
        boolean modified = false;

        if (settings.getSigningMode() == null) {
            settings.setSigningMode(SecuritySettings.SigningMode.SIGN);
            modified = true;
        }
        if (settings.getWhitelistMode() == null) {
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.AUTO);
            modified = true;
        }
        if (settings.getPackStripMode() == null) {
            settings.setPackStripMode(SecuritySettings.StripMode.MANUAL);
            modified = true;
        }
        if (settings.isSpoofAsVanilla() && settings.getWhitelistMode() != SecuritySettings.WhitelistMode.OFF) {
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.OFF);
            modified = true;
        }
        if (!settings.isSpoofAsVanilla() && settings.getWhitelistMode() == SecuritySettings.WhitelistMode.OFF) {
            settings.setWhitelistMode(SecuritySettings.WhitelistMode.AUTO);
            modified = true;
        }

        if (settings.getMaxPacketsPerSecond() < PolicyLimits.MIN_PACKETS_PER_SECOND
                || settings.getMaxPacketsPerSecond() > PolicyLimits.MAX_PACKETS_PER_SECOND) {
            settings.setMaxPacketsPerSecond(PolicyLimits.DEFAULT_PACKETS_PER_SECOND);
            modified = true;
        }
        if (settings.getPacketBurstSize() < PolicyLimits.MIN_BURST_SIZE
                || settings.getPacketBurstSize() > PolicyLimits.MAX_BURST_SIZE) {
            settings.setPacketBurstSize(PolicyLimits.DEFAULT_BURST_SIZE);
            modified = true;
        }
        if (settings.getMaxPacketsPerChannel() < PolicyLimits.MIN_PACKETS_PER_CHANNEL
                || settings.getMaxPacketsPerChannel() > PolicyLimits.MAX_PACKETS_PER_CHANNEL) {
            settings.setMaxPacketsPerChannel(PolicyLimits.DEFAULT_PACKETS_PER_CHANNEL);
            modified = true;
        }
        if (settings.getMaxPacketBytes() < PolicyLimits.MIN_PACKET_BYTES
                || settings.getMaxPacketBytes() > PolicyLimits.MAX_PACKET_BYTES) {
            settings.setMaxPacketBytes(PolicyLimits.DEFAULT_MAX_PACKET_BYTES);
            modified = true;
        }

        Set<String> cleanedDomains = new LinkedHashSet<>();
        for (String raw : settings.getCustomDomains()) {
            if (cleanedDomains.size() >= DomainAllowlist.MAX_CUSTOM_ENTRIES) break;
            String canonical = DomainAllowlist.canonicalPattern(raw);
            if (canonical != null && !DomainAllowlist.isBuiltIn(canonical)) cleanedDomains.add(canonical);
        }
        if (!cleanedDomains.equals(settings.getCustomDomains())) {
            settings.setCustomDomains(cleanedDomains);
            modified = true;
        }

        Set<String> cleanedMods = new LinkedHashSet<>();
        for (String modId : settings.getWhitelistedMods()) {
            if (cleanedMods.size() >= 512) break;
            if (modId != null && !modId.isEmpty() && modId.length() <= 128
                    && com.antimojangplus.utilities.InputValidator.isSafeDisplayString(modId, 128)) {
                cleanedMods.add(modId);
            }
        }
        if (!cleanedMods.equals(settings.getWhitelistedMods())) {
            settings.setWhitelistedMods(cleanedMods);
            modified = true;
        }

        return modified;
    }

    public static JsonObject toJson(SecuritySettings settings, ServerProfiles profiles) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", SCHEMA_VERSION);
        root.add("settings", settings == null ? new SecuritySettings().toJson() : settings.toJson());
        root.add("profiles", profiles == null ? new JsonObject() : profiles.toJson());
        return root;
    }

    public static String serialize(SecuritySettings settings, ServerProfiles profiles) {
        return GSON.toJson(toJson(settings, profiles));
    }

    /** Default document used for the reference file in the repository. */
    public static String defaultDocument() {
        return serialize(new SecuritySettings(), new ServerProfiles());
    }

    /** Compare two settings documents for the recently-changed list. */
    public static List<String> changedSettings(SecuritySettings before, SecuritySettings after) {
        if (before == null || after == null) return List.of();
        return ConfigDiff.changedKeys(before.toJson(), after.toJson());
    }
}
