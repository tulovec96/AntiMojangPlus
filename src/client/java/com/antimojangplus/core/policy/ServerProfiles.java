package com.antimojangplus.core.policy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bounded collection of per-server profiles (SEC-07, CFG-10).
 * The store never fetches anything; profiles come from the local config file or UI.
 */
public final class ServerProfiles {

    private final Map<String, ServerProfile> profiles = new LinkedHashMap<>();

    public List<ServerProfile> all() {
        return Collections.unmodifiableList(new ArrayList<>(profiles.values()));
    }

    public int size() {
        return profiles.size();
    }

    public ServerProfile get(String name) {
        return name == null ? null : profiles.get(name);
    }

    public boolean put(ServerProfile profile) {
        if (profile == null) return false;
        if (!profiles.containsKey(profile.getName()) && profiles.size() >= PolicyLimits.MAX_PROFILES) return false;
        profiles.put(profile.getName(), profile);
        return true;
    }

    public boolean remove(String name) {
        return name != null && profiles.remove(name) != null;
    }

    public ServerProfile copy(String name, String newName) {
        ServerProfile source = get(name);
        if (source == null || newName == null || newName.trim().isEmpty()) return null;
        String trimmed = newName.trim();
        if ((!profiles.containsKey(trimmed) && profiles.size() >= PolicyLimits.MAX_PROFILES)
                || trimmed.length() > PolicyLimits.MAX_PROFILE_NAME_LENGTH) {
            return null;
        }
        try {
            ServerProfile copy = source.copyWithName(trimmed);
            profiles.put(trimmed, copy);
            return copy;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Find the first profile (in insertion order) whose host pattern matches. */
    public ServerProfile findByHost(String host) {
        if (host == null) return null;
        for (ServerProfile profile : profiles.values()) {
            if (profile.matchesHost(host)) return profile;
        }
        return null;
    }

    public void clear() {
        profiles.clear();
    }

    public JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (Map.Entry<String, ServerProfile> e : profiles.entrySet()) {
            root.add(e.getKey(), e.getValue().toJson());
        }
        return root;
    }

    public static ServerProfiles fromJson(JsonElement element) {
        ServerProfiles result = new ServerProfiles();
        if (element == null || !element.isJsonObject()) return result;
        JsonObject root = element.getAsJsonObject();
        for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            if (result.profiles.size() >= PolicyLimits.MAX_PROFILES) break;
            ServerProfile profile = ServerProfile.fromJson(e.getKey(), e.getValue());
            if (profile != null) result.profiles.put(profile.getName(), profile);
        }
        return result;
    }
}
