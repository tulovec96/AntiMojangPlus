package com.antimojangplus.core.policy;

import com.antimojangplus.server_access.DomainAllowlist;
import com.antimojangplus.utilities.InputValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * Local rule tester shared by the hostname tester and profile editor (SEC-08, FUT-04).
 * Uses the same matcher code as the live guards.
 */
public final class RuleTester {
    private RuleTester() {}

    public record Match(String source, String pattern, String reason) {}

    public static List<Match> testHost(String input, boolean allowAllBlockedServers,
            ServerProfiles profiles, LocalRules rules) {
        List<Match> matches = new ArrayList<>();
        String host = InputValidator.canonicalHost(input, false);
        if (host == null) {
            matches.add(new Match("invalid", "", "Not a valid hostname"));
            return matches;
        }
        matches.add(new Match("host", host, "Normalized hostname"));

        if (allowAllBlockedServers) {
            matches.add(new Match("serverAccess", "*", "Allow-all blocked-server bypass is ON; every host is allowed"));
        }
        String builtIn = DomainAllowlist.firstMatch(host);
        if (builtIn != null) {
            matches.add(new Match("allowlist", builtIn, "Matches built-in or custom allowlist entry"));
        } else {
            matches.add(new Match("allowlist", "", "No allowlist entry matches"));
        }
        if (profiles != null) {
            ServerProfile profile = profiles.findByHost(host);
            if (profile != null) {
                matches.add(new Match("profile", profile.getMatch(), "Profile: " + profile.getName()));
            } else {
                matches.add(new Match("profile", "", "No server profile matches"));
            }
        }
        if (rules != null) {
            LocalRules.Decision decision = rules.evaluateHost(host);
            if (decision != LocalRules.Decision.NONE) {
                matches.add(new Match("rules", host, "Local rule: " + decision.name()));
            } else {
                matches.add(new Match("rules", "", "No local host rule matches"));
            }
        }
        return matches;
    }

    public static List<Match> testChannel(String channel, ServerProfiles profiles, LocalRules rules) {
        List<Match> matches = new ArrayList<>();
        if (channel == null || channel.isEmpty()) {
            matches.add(new Match("invalid", "", "Enter a channel id like mod:channel"));
            return matches;
        }
        boolean valid = InputValidator.isValidIdentifier(channel);
        matches.add(new Match("identifier", channel, valid ? "Valid identifier" : "Invalid identifier"));
        if (profiles != null) {
            for (ServerProfile profile : profiles.all()) {
                if (profile.getChannelDenylist().contains(channel)) {
                    matches.add(new Match("profileDeny", profile.getMatch(), "Denied by profile " + profile.getName()));
                }
                if (profile.getChannelAllowlist().contains(channel)) {
                    matches.add(new Match("profileAllow", profile.getMatch(), "Allowed by profile " + profile.getName()));
                }
            }
        }
        if (rules != null) {
            LocalRules.Decision decision = rules.evaluateChannel(channel);
            if (decision != LocalRules.Decision.NONE) {
                matches.add(new Match("rules", channel, "Local rule: " + decision.name()));
            }
        }
        return matches;
    }
}
