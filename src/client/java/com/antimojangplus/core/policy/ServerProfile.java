package com.antimojangplus.core.policy;

import com.antimojangplus.core.config.SecuritySettings;
import com.antimojangplus.utilities.InputValidator;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Per-server protection profile (SEC-07, CFG-10).
 * Holds optional overrides that are applied on top of the global settings while
 * connected to a matching host, plus optional channel allow/deny lists (NET-05).
 */
public final class ServerProfile {

    public static final int MAX_CHANNEL_ENTRIES = 256;

    private final String name;
    private final String match;
    private Boolean translationProtection;
    private Boolean blockLocalPackUrls;
    private Boolean stripModShaders;
    private Boolean isolatePackCache;
    private Boolean showAlerts;
    private Boolean showToasts;
    private Boolean signingOff;
    private Boolean disableTelemetry;
    private Boolean packetRateLimitEnabled;
    private Integer maxPacketsPerSecond;
    private Boolean abuseBlockingEnabled;
    private final Set<String> channelAllowlist = new LinkedHashSet<>();
    private final Set<String> channelDenylist = new LinkedHashSet<>();

    public ServerProfile(String name, String match) {
        String safeName = name == null ? "" : name.trim();
        if (safeName.isEmpty() || safeName.length() > PolicyLimits.MAX_PROFILE_NAME_LENGTH
                || !InputSanitizer.isSafeDisplayString(safeName, PolicyLimits.MAX_PROFILE_NAME_LENGTH)) {
            throw new IllegalArgumentException("invalid profile name");
        }
        String safeMatch = canonicalMatch(match);
        if (safeMatch == null) throw new IllegalArgumentException("invalid profile host pattern");
        this.name = safeName;
        this.match = safeMatch;
    }

    public static String canonicalMatch(String raw) {
        if (raw == null) return null;
        String host = raw.trim();
        boolean wildcard = host.startsWith("*.");
        String base = wildcard ? host.substring(2) : host;
        String canonical = InputValidator.canonicalHost(base, false);
        if (canonical == null) return null;
        return wildcard ? "*." + canonical : canonical;
    }

    public boolean matchesHost(String host) {
        return matches(match, host);
    }

    public static boolean matches(String pattern, String host) {
        String h = InputValidator.canonicalHost(host, false);
        String p = canonicalMatch(pattern);
        if (h == null || p == null) return false;
        if (!p.startsWith("*.")) return h.equals(p);
        String base = p.substring(2);
        return h.equals(base) || h.endsWith("." + base);
    }

    public String getName() { return name; }
    public String getMatch() { return match; }

    public Boolean getTranslationProtection() { return translationProtection; }
    public ServerProfile setTranslationProtection(Boolean value) { this.translationProtection = value; return this; }
    public Boolean getBlockLocalPackUrls() { return blockLocalPackUrls; }
    public ServerProfile setBlockLocalPackUrls(Boolean value) { this.blockLocalPackUrls = value; return this; }
    public Boolean getStripModShaders() { return stripModShaders; }
    public ServerProfile setStripModShaders(Boolean value) { this.stripModShaders = value; return this; }
    public Boolean getIsolatePackCache() { return isolatePackCache; }
    public ServerProfile setIsolatePackCache(Boolean value) { this.isolatePackCache = value; return this; }
    public Boolean getShowAlerts() { return showAlerts; }
    public ServerProfile setShowAlerts(Boolean value) { this.showAlerts = value; return this; }
    public Boolean getShowToasts() { return showToasts; }
    public ServerProfile setShowToasts(Boolean value) { this.showToasts = value; return this; }
    public Boolean getSigningOff() { return signingOff; }
    public ServerProfile setSigningOff(Boolean value) { this.signingOff = value; return this; }
    public Boolean getDisableTelemetry() { return disableTelemetry; }
    public ServerProfile setDisableTelemetry(Boolean value) { this.disableTelemetry = value; return this; }
    public Boolean getPacketRateLimitEnabled() { return packetRateLimitEnabled; }
    public ServerProfile setPacketRateLimitEnabled(Boolean value) { this.packetRateLimitEnabled = value; return this; }
    public Integer getMaxPacketsPerSecond() { return maxPacketsPerSecond; }
    public ServerProfile setMaxPacketsPerSecond(Integer value) {
        if (value != null && (value < PolicyLimits.MIN_PACKETS_PER_SECOND || value > PolicyLimits.MAX_PACKETS_PER_SECOND)) {
            throw new IllegalArgumentException("maxPacketsPerSecond out of range");
        }
        this.maxPacketsPerSecond = value;
        return this;
    }
    public Boolean getAbuseBlockingEnabled() { return abuseBlockingEnabled; }
    public ServerProfile setAbuseBlockingEnabled(Boolean value) { this.abuseBlockingEnabled = value; return this; }

    public Set<String> getChannelAllowlist() { return Collections.unmodifiableSet(channelAllowlist); }
    public Set<String> getChannelDenylist() { return Collections.unmodifiableSet(channelDenylist); }

    public ServerProfile addChannelAllow(String channel) {
        addChannel(channelAllowlist, channel);
        return this;
    }

    public ServerProfile addChannelDeny(String channel) {
        addChannel(channelDenylist, channel);
        return this;
    }

    private static void addChannel(Set<String> target, String channel) {
        if (channel == null || channel.isEmpty() || channel.length() > PolicyLimits.MAX_IDENTIFIER_LENGTH) {
            throw new IllegalArgumentException("invalid channel");
        }
        if (target.size() >= MAX_CHANNEL_ENTRIES) throw new IllegalArgumentException("too many channel rules");
        target.add(channel);
    }

    /** Apply this profile's non-null overrides to the given settings object. */
    public void applyTo(SecuritySettings s) {
        if (translationProtection != null) s.setTranslationProtection(translationProtection);
        if (blockLocalPackUrls != null) s.setBlockLocalPackUrls(blockLocalPackUrls);
        if (stripModShaders != null) s.setStripModShaders(stripModShaders);
        if (isolatePackCache != null) s.setIsolatePackCache(isolatePackCache);
        if (showAlerts != null) s.setShowAlerts(showAlerts);
        if (showToasts != null) s.setShowToasts(showToasts);
        if (signingOff != null) s.setSigningMode(signingOff ? SecuritySettings.SigningMode.OFF : SecuritySettings.SigningMode.SIGN);
        if (disableTelemetry != null) s.setDisableTelemetry(disableTelemetry);
        if (packetRateLimitEnabled != null) s.setPacketRateLimitEnabled(packetRateLimitEnabled);
        if (maxPacketsPerSecond != null) s.setMaxPacketsPerSecond(maxPacketsPerSecond);
        if (abuseBlockingEnabled != null) s.setAbuseBlockingEnabled(abuseBlockingEnabled);
    }

    public ServerProfile copyWithName(String newName) {
        ServerProfile copy = new ServerProfile(newName, match);
        copy.translationProtection = translationProtection;
        copy.blockLocalPackUrls = blockLocalPackUrls;
        copy.stripModShaders = stripModShaders;
        copy.isolatePackCache = isolatePackCache;
        copy.showAlerts = showAlerts;
        copy.showToasts = showToasts;
        copy.signingOff = signingOff;
        copy.disableTelemetry = disableTelemetry;
        copy.packetRateLimitEnabled = packetRateLimitEnabled;
        copy.maxPacketsPerSecond = maxPacketsPerSecond;
        copy.abuseBlockingEnabled = abuseBlockingEnabled;
        copy.channelAllowlist.addAll(channelAllowlist);
        copy.channelDenylist.addAll(channelDenylist);
        return copy;
    }

    /** Create a profile from the current global settings for a host. */
    public static ServerProfile fromSettings(String name, String match, SecuritySettings s) {
        ServerProfile p = new ServerProfile(name, match);
        p.setTranslationProtection(s.isTranslationProtectionEnabled());
        p.setBlockLocalPackUrls(s.isBlockLocalPackUrls());
        p.setStripModShaders(s.isStripModShaders());
        p.setIsolatePackCache(s.isIsolatePackCache());
        p.setShowAlerts(s.isShowAlerts());
        p.setShowToasts(s.isShowToasts());
        p.setSigningOff(s.shouldNotSign());
        p.setDisableTelemetry(s.isDisableTelemetry());
        p.setPacketRateLimitEnabled(s.isPacketRateLimitEnabled());
        p.setMaxPacketsPerSecond(s.getMaxPacketsPerSecond());
        p.setAbuseBlockingEnabled(s.isAbuseBlockingEnabled());
        return p;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("match", match);
        if (translationProtection != null) json.addProperty("translationProtection", translationProtection);
        if (blockLocalPackUrls != null) json.addProperty("blockLocalPackUrls", blockLocalPackUrls);
        if (stripModShaders != null) json.addProperty("stripModShaders", stripModShaders);
        if (isolatePackCache != null) json.addProperty("isolatePackCache", isolatePackCache);
        if (showAlerts != null) json.addProperty("showAlerts", showAlerts);
        if (showToasts != null) json.addProperty("showToasts", showToasts);
        if (signingOff != null) json.addProperty("signingOff", signingOff);
        if (disableTelemetry != null) json.addProperty("disableTelemetry", disableTelemetry);
        if (packetRateLimitEnabled != null) json.addProperty("packetRateLimitEnabled", packetRateLimitEnabled);
        if (maxPacketsPerSecond != null) json.addProperty("maxPacketsPerSecond", maxPacketsPerSecond);
        if (abuseBlockingEnabled != null) json.addProperty("abuseBlockingEnabled", abuseBlockingEnabled);
        if (!channelAllowlist.isEmpty()) json.add("channelAllowlist", stringArray(channelAllowlist));
        if (!channelDenylist.isEmpty()) json.add("channelDenylist", stringArray(channelDenylist));
        return json;
    }

    public static ServerProfile fromJson(String name, JsonElement element) {
        if (element == null || !element.isJsonObject()) return null;
        JsonObject json = element.getAsJsonObject();
        if (!json.has("match") || !json.get("match").isJsonPrimitive()) return null;
        ServerProfile p;
        try {
            p = new ServerProfile(name, json.get("match").getAsString());
        } catch (IllegalArgumentException e) {
            return null;
        }
        p.translationProtection = optBoolean(json, "translationProtection");
        p.blockLocalPackUrls = optBoolean(json, "blockLocalPackUrls");
        p.stripModShaders = optBoolean(json, "stripModShaders");
        p.isolatePackCache = optBoolean(json, "isolatePackCache");
        p.showAlerts = optBoolean(json, "showAlerts");
        p.showToasts = optBoolean(json, "showToasts");
        p.signingOff = optBoolean(json, "signingOff");
        p.disableTelemetry = optBoolean(json, "disableTelemetry");
        p.packetRateLimitEnabled = optBoolean(json, "packetRateLimitEnabled");
        Integer max = optInt(json, "maxPacketsPerSecond");
        if (max != null && max >= PolicyLimits.MIN_PACKETS_PER_SECOND && max <= PolicyLimits.MAX_PACKETS_PER_SECOND) {
            p.maxPacketsPerSecond = max;
        }
        p.abuseBlockingEnabled = optBoolean(json, "abuseBlockingEnabled");
        readStrings(json, "channelAllowlist", p.channelAllowlist);
        readStrings(json, "channelDenylist", p.channelDenylist);
        return p;
    }

    private static JsonArray stringArray(Set<String> values) {
        JsonArray arr = new JsonArray();
        for (String v : values) arr.add(v);
        return arr;
    }

    private static void readStrings(JsonObject json, String key, Set<String> out) {
        if (!json.has(key) || !json.get(key).isJsonArray()) return;
        JsonArray arr = json.getAsJsonArray(key);
        for (int i = 0; i < arr.size() && out.size() < MAX_CHANNEL_ENTRIES; i++) {
            JsonElement e = arr.get(i);
            if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
                String s = e.getAsString();
                if (s.length() <= PolicyLimits.MAX_IDENTIFIER_LENGTH) out.add(s);
            }
        }
    }

    private static Boolean optBoolean(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonElement e = json.get(key);
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) return null;
        return e.getAsBoolean();
    }

    private static Integer optInt(JsonObject json, String key) {
        if (!json.has(key)) return null;
        JsonElement e = json.get(key);
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) return null;
        try {
            return e.getAsInt();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    @Override
    public String toString() {
        return name + " (" + match.toLowerCase(Locale.ROOT) + ")";
    }
}
