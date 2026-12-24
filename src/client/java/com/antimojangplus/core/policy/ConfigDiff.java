package com.antimojangplus.core.policy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Compares two settings JSON objects and lists changed top-level keys (CFG-13). */
public final class ConfigDiff {
    private ConfigDiff() {}

    public static List<String> changedKeys(JsonObject before, JsonObject after) {
        if (before == null || after == null) return Collections.emptyList();
        List<String> changed = new ArrayList<>();
        java.util.Set<String> keys = new java.util.TreeSet<>();
        keys.addAll(before.keySet());
        keys.addAll(after.keySet());
        for (String key : keys) {
            JsonElement a = before.get(key);
            JsonElement b = after.get(key);
            if (!Objects.equals(a, b)) changed.add(key);
        }
        return changed;
    }

    public static JsonObject copy(JsonObject source) {
        if (source == null) return new JsonObject();
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> e : source.entrySet()) {
            JsonElement value = e.getValue();
            if (value instanceof JsonObject obj) {
                out.add(e.getKey(), copy(obj));
            } else if (value instanceof JsonArray arr) {
                out.add(e.getKey(), arr.deepCopy());
            } else if (value != null) {
                out.add(e.getKey(), value.deepCopy());
            }
        }
        return out;
    }
}
