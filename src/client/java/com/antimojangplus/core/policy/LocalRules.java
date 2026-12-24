package com.antimojangplus.core.policy;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Strict parser and evaluator for the optional declarative local rules file
 * (SEC-14, FUT-04). Data only: no code execution, no remote fetch, unknown
 * fields are rejected. First matching rule wins; deny wins over a later allow.
 */
public final class LocalRules {

    public enum Decision {
        ALLOW,
        DENY,
        NONE
    }

    public record Rule(String action, String target, String pattern) {}

    public static final class RuleParseException extends Exception {
        public RuleParseException(String message) {
            super(message);
        }
    }

    private static final Set<String> TOP_KEYS = Set.of("version", "rules");
    private static final Set<String> RULE_KEYS = Set.of("action", "target", "pattern");
    private static final Set<String> ACTIONS = Set.of("allow", "deny");
    private static final Set<String> TARGETS = Set.of("channel", "host", "packet");

    private final List<Rule> rules;

    private LocalRules(List<Rule> rules) {
        this.rules = Collections.unmodifiableList(rules);
    }

    public static LocalRules empty() {
        return new LocalRules(new ArrayList<>());
    }

    public static LocalRules parse(String json) throws RuleParseException {
        if (json == null || json.trim().isEmpty()) throw new RuleParseException("empty rules file");
        if (json.length() > PolicyLimits.MAX_CONFIG_BYTES) throw new RuleParseException("rules file too large");
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) throw new RuleParseException("root must be an object");
            root = parsed.getAsJsonObject();
        } catch (RuleParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new RuleParseException("invalid JSON");
        }
        for (String key : root.keySet()) {
            if (!TOP_KEYS.contains(key)) throw new RuleParseException("unknown field: " + key);
        }
        if (!root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.getAsJsonPrimitive("version").isNumber()
                || root.get("version").getAsInt() != 1) {
            throw new RuleParseException("unsupported rules version");
        }
        if (!root.has("rules") || !root.get("rules").isJsonArray()) {
            throw new RuleParseException("rules array missing");
        }
        JsonArray arr = root.getAsJsonArray("rules");
        if (arr.size() > PolicyLimits.MAX_RULES) throw new RuleParseException("too many rules");
        List<Rule> out = new ArrayList<>();
        for (JsonElement element : arr) {
            if (!element.isJsonObject()) throw new RuleParseException("rule must be an object");
            JsonObject obj = element.getAsJsonObject();
            for (String key : obj.keySet()) {
                if (!RULE_KEYS.contains(key)) throw new RuleParseException("unknown rule field: " + key);
            }
            String action = stringField(obj, "action");
            String target = stringField(obj, "target");
            String pattern = stringField(obj, "pattern");
            if (!ACTIONS.contains(action)) throw new RuleParseException("invalid action");
            if (!TARGETS.contains(target)) throw new RuleParseException("invalid target");
            validatePattern(target, pattern);
            out.add(new Rule(action, target, pattern));
        }
        return new LocalRules(out);
    }

    private static String stringField(JsonObject obj, String key) throws RuleParseException {
        if (!obj.has(key) || !obj.get(key).isJsonPrimitive()
                || !obj.getAsJsonPrimitive(key).isString()) {
            throw new RuleParseException("missing string field: " + key);
        }
        String value = obj.get(key).getAsString();
        if (value.isEmpty() || value.length() > PolicyLimits.MAX_IDENTIFIER_LENGTH + PolicyLimits.MAX_HOSTNAME_LENGTH) {
            throw new RuleParseException("invalid field length: " + key);
        }
        return value;
    }

    private static void validatePattern(String target, String pattern) throws RuleParseException {
        switch (target) {
            case "channel" -> {
                if (pattern.equals("*")) return;
                int colon = pattern.indexOf(':');
                if (colon <= 0) throw new RuleParseException("invalid channel pattern");
                String ns = pattern.substring(0, colon);
                String path = pattern.substring(colon + 1);
                if (!ns.equals("*") && InputSanitizer.isSafeDisplayString(ns, 64) && ns.matches("[a-z0-9_.-]+")) {
                    // valid namespace
                } else if (!ns.equals("*")) {
                    throw new RuleParseException("invalid channel namespace");
                }
                if (!path.equals("*")) {
                    if (!InputSanitizer.isSafeDisplayString(path, 256) || !path.matches("[a-z0-9/._*-]+")) {
                        throw new RuleParseException("invalid channel path");
                    }
                    int star = path.indexOf('*');
                    if (star >= 0 && star != path.length() - 1) throw new RuleParseException("wildcard must be last");
                }
            }
            case "host" -> {
                if (ServerProfile.canonicalMatch(pattern) == null) {
                    throw new RuleParseException("invalid host pattern");
                }
            }
            case "packet" -> {
                if (!pattern.equals("*") && !InputSanitizer.isSafeDisplayString(pattern, 256)) {
                    throw new RuleParseException("invalid packet pattern");
                }
                int star = pattern.indexOf('*');
                if (star >= 0 && star != pattern.length() - 1) throw new RuleParseException("wildcard must be last");
            }
            default -> throw new RuleParseException("invalid target");
        }
    }

    public List<Rule> all() {
        return rules;
    }

    public Decision evaluateChannel(String channelId) {
        if (channelId == null) return Decision.NONE;
        for (Rule rule : rules) {
            if (!rule.target().equals("channel")) continue;
            if (matchesChannel(rule.pattern(), channelId)) return decision(rule.action());
        }
        return Decision.NONE;
    }

    public Decision evaluateHost(String host) {
        if (host == null) return Decision.NONE;
        for (Rule rule : rules) {
            if (!rule.target().equals("host")) continue;
            if (matchesHost(rule.pattern(), host)) return decision(rule.action());
        }
        return Decision.NONE;
    }

    public Decision evaluatePacket(String packetName) {
        if (packetName == null) return Decision.NONE;
        for (Rule rule : rules) {
            if (!rule.target().equals("packet")) continue;
            if (matchesPrefix(rule.pattern(), packetName)) return decision(rule.action());
        }
        return Decision.NONE;
    }

    private static Decision decision(String action) {
        return action.equals("allow") ? Decision.ALLOW : Decision.DENY;
    }

    private static boolean matchesChannel(String pattern, String channelId) {
        if (pattern.equals("*")) return true;
        int pColon = pattern.indexOf(':');
        int cColon = channelId.indexOf(':');
        if (pColon <= 0 || cColon <= 0) return false;
        String pNs = pattern.substring(0, pColon);
        String pPath = pattern.substring(pColon + 1);
        String cNs = channelId.substring(0, cColon);
        String cPath = channelId.substring(cColon + 1);
        if (!pNs.equals("*") && !pNs.equals(cNs)) return false;
        if (pPath.equals("*")) return true;
        if (pPath.endsWith("*")) return cPath.startsWith(pPath.substring(0, pPath.length() - 1));
        return pPath.equals(cPath);
    }

    private static boolean matchesHost(String pattern, String host) {
        String canonicalPattern = ServerProfile.canonicalMatch(pattern);
        if (canonicalPattern == null) return false;
        return ServerProfile.matches(canonicalPattern, host);
    }

    private static boolean matchesPrefix(String pattern, String value) {
        if (pattern.equals("*")) return true;
        if (pattern.endsWith("*")) return value.startsWith(pattern.substring(0, pattern.length() - 1));
        return pattern.equals(value);
    }
}
