import com.antimojangplus.core.config.ConfigCodec;
import com.antimojangplus.core.config.SecuritySettings;
import com.antimojangplus.core.config.SettingsSnapshot;
import com.antimojangplus.core.policy.AdaptiveLimiter;
import com.antimojangplus.core.policy.AuditLog;
import com.antimojangplus.core.policy.ComponentPolicy;
import com.antimojangplus.core.policy.ConfigBackups;
import com.antimojangplus.core.policy.ConfigDiff;
import com.antimojangplus.core.policy.DiagnosticsReport;
import com.antimojangplus.core.policy.DnsAnswerCache;
import com.antimojangplus.core.policy.IpAddressPolicy;
import com.antimojangplus.core.policy.LocalRules;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.policy.Redactor;
import com.antimojangplus.core.policy.RiskWarnings;
import com.antimojangplus.core.policy.RotatingFileLog;
import com.antimojangplus.core.policy.RuleTester;
import com.antimojangplus.core.policy.SecurityMetrics;
import com.antimojangplus.core.policy.ServerProfile;
import com.antimojangplus.core.policy.ServerProfiles;
import com.antimojangplus.core.policy.SettingsPresets;
import com.antimojangplus.core.policy.StartupGuard;
import com.antimojangplus.core.policy.UrlPolicy;
import com.antimojangplus.core.security.SecurityDecision;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.monitoring.AbuseTracker;
import com.antimojangplus.network.RateLimiter;
import com.antimojangplus.permissions.PermissionService;
import com.antimojangplus.server_access.DomainAllowlist;
import com.antimojangplus.utilities.InputValidator;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Standalone unit tests for the pure-Java core of AntiMojangPlus.
 * Hand-rolled runner (no external test framework). Run with tests/run-tests.sh.
 */
public final class SecurityCoreTests {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        testInputValidator();
        testDomainAllowlist();
        testRateLimiter();
        testAbuseTracker();
        testPermissionService();
        testModuleMetadata();
        testConfig();
        testConfigMigrations();
        testConfigProfilesAndPresets();
        testIpAddresses();
        testUrlPolicy();
        testDnsCache();
        testComponentPolicy();
        testRedaction();
        testAuditLog();
        testAdaptiveLimiter();
        testMetrics();
        testServerProfiles();
        testRiskWarnings();
        testLocalRules();
        testRuleTester();
        testDiagnostics();
        testStartupGuard();
        testRotatingLog();
        testBackups();
        testConfigDiff();
        testFuzz();
        System.out.println("TESTS: passed=" + passed + " failed=" + failed);
        if (failed > 0) System.exit(1);
    }

    private static void testInputValidator() {
        check("id valid", InputValidator.isValidIdentifier("minecraft", "brand"));
        check("id invalid namespace", !InputValidator.isValidIdentifier("Minecraft", "brand"));
        check("id invalid path traversal", !InputValidator.isValidIdentifier("mod", "../secret"));
        check("id invalid empty", !InputValidator.isValidIdentifier("", "x"));
        check("id full valid", InputValidator.isValidIdentifier("mod:path/to_thing"));
        check("id full invalid double colon", !InputValidator.isValidIdentifier("mod:a:b"));
        check("id full too long", !InputValidator.isValidIdentifier("a:" + "b".repeat(400)));
        check("channel id alias", InputValidator.isValidChannelId("mod:channel"));
        check("control check", InputValidator.hasNoControlChars("hello", 10) && !InputValidator.hasNoControlChars("he\u0000llo", 10));

        check("host valid", "example.com".equals(InputValidator.canonicalHost("EXAMPLE.com", false)));
        check("host wildcard valid", "*.example.com".equals(InputValidator.canonicalHost("*.Example.COM", true)));
        check("host wildcard rejected when disabled", InputValidator.canonicalHost("*.example.com", false) == null);
        check("host port valid", "example.com".equals(InputValidator.canonicalHost("example.com:25565", false)));
        check("host bad port", InputValidator.canonicalHost("example.com:99999", false) == null);
        check("host space rejected", InputValidator.canonicalHost("exa mple.com", false) == null);
        check("host control rejected", InputValidator.canonicalHost("exa\u0000mple.com", false) == null);
        check("host too long rejected", InputValidator.canonicalHost("a".repeat(300) + ".com", false) == null);
        check("host IPv6 valid", "2001:db8::1".equals(InputValidator.canonicalHost("[2001:db8::1]", false)));
        check("host trailing dot", "example.com".equals(InputValidator.canonicalHost("example.com.", false)));

        check("safe string ok", InputValidator.isSafeDisplayString("hello world", 32));
        check("safe string control rejected", !InputValidator.isSafeDisplayString("hi\u0007", 32));
        check("safe string length enforced", !InputValidator.isSafeDisplayString("123456", 5));
        check("truncate", InputValidator.truncate("abcdef", 3).equals("abc...(6 chars)"));
        check("clamp in range", InputValidator.clampInt(500, 100, 1000, 42) == 500);
        check("clamp fallback", InputValidator.clampInt(5, 100, 1000, 42) == 42);
    }

    private static void testDomainAllowlist() {
        check("built-in 9b9t allowed", DomainAllowlist.contains("9b9t.com"));
        check("built-in subdomain allowed", DomainAllowlist.contains("play.9b9t.org"));
        check("built-in 2b2t allowed", DomainAllowlist.contains("2b2t.com"));
        check("built-in unknown blocked", !DomainAllowlist.contains("evil.example"));
        check("built-in IDN/trailing dot", DomainAllowlist.contains("PLAY.9B9T.COM."));
        check("first match builtin", "*.9b9t.com".equals(DomainAllowlist.firstMatch("play.9b9t.com")));
        check("first match none", DomainAllowlist.firstMatch("evil.example") == null);

        DomainAllowlist.setCustomDomains(List.of("*.example.org", "play.example.net", "bad host", "a", "*.example.org"));
        check("custom wildcard base", DomainAllowlist.contains("example.org"));
        check("custom wildcard sub", DomainAllowlist.contains("sub.example.org"));
        check("custom exact", DomainAllowlist.contains("play.example.net"));
        check("custom exact does not match sub", !DomainAllowlist.contains("x.play.example.net"));
        check("allowAll mode allows any blocked host", DomainAllowlist.allows("evil.example.com", true));
        check("allowlist mode blocks unknown host", !DomainAllowlist.allows("evil.example.com", false));
        check("allowlist mode allows built-in host", DomainAllowlist.allows("play.9b9t.org", false));
        check("allowlist mode allows custom host", DomainAllowlist.allows("sub.example.org", false));
        check("invalid custom rejected", DomainAllowlist.canonicalPattern("bad host") == null);
        check("single label rejected", DomainAllowlist.canonicalPattern("localhost") == null);
        check("wildcard canonical", "*.example.org".equals(DomainAllowlist.canonicalPattern(" *.Example.org ")));

        String[] many = new String[400];
        for (int i = 0; i < many.length; i++) many[i] = "host" + i + ".example.com";
        DomainAllowlist.setCustomDomains(List.of(many));
        check("custom cap enforced", DomainAllowlist.getCustomDomains().size() == DomainAllowlist.MAX_CUSTOM_ENTRIES);
        check("entry past cap not allowed", !DomainAllowlist.contains("host399.example.com"));

        DomainAllowlist.setCustomDomains(null);
        check("null custom cleared", DomainAllowlist.getCustomDomains().isEmpty());
        check("null host not allowed", !DomainAllowlist.contains(null));
        check("malformed host not allowed", !DomainAllowlist.contains("http://9b9t.com"));
    }

    private static void testRateLimiter() {
        RateLimiter limiter = new RateLimiter(5, 0.0001, 100);
        int allowed = 0;
        for (int i = 0; i < 10; i++) if (limiter.tryAcquire("key")) allowed++;
        check("rate limiter burst capped", allowed == 5);
        check("rate limiter denies recorded", limiter.getDeniedCount() == 5);
        check("rate limiter separate keys", limiter.tryAcquire("other"));
        check("rate limiter capacity getter", limiter.getCapacity() == 5.0);

        RateLimiter bounded = new RateLimiter(1, 1, 3);
        for (int i = 0; i < 10; i++) bounded.tryAcquire("k" + i);
        check("rate limiter key cap", bounded.trackedKeys() <= 3);

        check("rate limiter rejects invalid capacity", throwsIllegal(() -> new RateLimiter(0, 1, 1)));
        check("rate limiter rejects invalid refill", throwsIllegal(() -> new RateLimiter(1, 0, 1)));
        check("rate limiter rejects invalid keys", throwsIllegal(() -> new RateLimiter(1, 1, 0)));

        // Deterministic clock: burst then refill
        AtomicLong nanos = new AtomicLong(0);
        RateLimiter clocked = new RateLimiter(3, 2, 10, nanos::get);
        check("clocked burst 1", clocked.tryAcquire("a"));
        check("clocked burst 2", clocked.tryAcquire("a"));
        check("clocked burst 3", clocked.tryAcquire("a"));
        check("clocked burst 4 denied", !clocked.tryAcquire("a"));
        nanos.addAndGet(500_000_000L); // 0.5s * 2/s = 1 token
        check("clocked refill after half second", clocked.tryAcquire("a"));
        check("clocked refill only one token", !clocked.tryAcquire("a"));
        nanos.addAndGet(10_000_000_000L);
        int afterLong = 0;
        for (int i = 0; i < 10; i++) if (clocked.tryAcquire("a")) afterLong++;
        check("clocked refill capped at capacity", afterLong == 3);
        clocked.reset();
        check("clocked reset clears buckets", clocked.trackedKeys() == 0 && clocked.getDeniedCount() == 0);
    }

    private static void testAbuseTracker() {
        AbuseTracker tracker = new AbuseTracker(3, 1000, 5);
        check("abuse 1 allow", tracker.record("m", 0) == AbuseTracker.Response.ALLOW);
        check("abuse 2 allow", tracker.record("m", 10) == AbuseTracker.Response.ALLOW);
        check("abuse 3 throttle", tracker.record("m", 20) == AbuseTracker.Response.THROTTLE);
        check("abuse log only when blocking disabled",
                tracker.record("m", 30, false) == AbuseTracker.Response.LOG_ONLY);
        check("abuse window reset", tracker.record("m", 2000) == AbuseTracker.Response.ALLOW);
        check("abuse count resets in new window", tracker.count("m") == 1);
        check("abuse count missing subject", tracker.count("nope") == 0);
        check("abuse clock backwards resets", tracker.record("m", 0) == AbuseTracker.Response.ALLOW);

        AbuseTracker bounded = new AbuseTracker(1, 1000, 3);
        for (int i = 0; i < 10; i++) bounded.record("s" + i, 0);
        check("abuse subject cap", bounded.trackedSubjects() <= 3);
        bounded.reset();
        check("abuse reset", bounded.trackedSubjects() == 0);
        check("abuse invalid threshold", throwsIllegal(() -> new AbuseTracker(0, 1, 1)));
    }

    private static void testPermissionService() {
        check("block all denies listed mod", !PermissionService.isModAllowed(
                PermissionService.Mode.BLOCK_ALL, true, true, false));
        check("auto allows channel mod", PermissionService.isModAllowed(
                PermissionService.Mode.AUTO, true, false, false));
        check("auto denies no-channel mod", !PermissionService.isModAllowed(
                PermissionService.Mode.AUTO, false, true, false));
        check("custom allows listed mod", PermissionService.isModAllowed(
                PermissionService.Mode.CUSTOM, false, true, false));
        check("custom denies unlisted mod", !PermissionService.isModAllowed(
                PermissionService.Mode.CUSTOM, true, false, false));
        check("dependency closure allowed", PermissionService.isModAllowed(
                PermissionService.Mode.BLOCK_ALL, false, false, true));
        check("null mode denied", !PermissionService.isModAllowed((PermissionService.Mode) null, true, true, true));
        check("null mode name denied", !PermissionService.isModAllowed((String) null, true, true, true));
        check("unknown mode denied", !PermissionService.isModAllowed("WHATEVER", true, true, true));
        check("admin command requires opt-in", !PermissionService.canUseAdminCommand(false)
                && PermissionService.canUseAdminCommand(true));
        check("local admin needs explicit confirmation", !PermissionService.canPerformLocalAdminAction(false));
    }

    private static void testModuleMetadata() {
        for (SecurityModule module : SecurityModule.values()) {
            check("module category set: " + module, module.getCategory() != null);
        }
        check("decision values present", SecurityDecision.values().length == 3);
    }

    private static void testConfig() throws Exception {
        SecuritySettings defaults = new SecuritySettings();
        check("default max packets", defaults.getMaxPacketsPerSecond() == PolicyLimits.DEFAULT_PACKETS_PER_SECOND);
        check("default burst", defaults.getPacketBurstSize() == PolicyLimits.DEFAULT_BURST_SIZE);
        check("default channel limit", defaults.getMaxPacketsPerChannel() == PolicyLimits.DEFAULT_PACKETS_PER_CHANNEL);
        check("default max packet bytes", defaults.getMaxPacketBytes() == PolicyLimits.DEFAULT_MAX_PACKET_BYTES);
        check("default channel rate on", defaults.isChannelRateLimitEnabled());
        check("default adaptive on", defaults.isAdaptiveRateLimitEnabled());
        check("default fonts off", !defaults.isStripServerPackFonts());
        check("default rules off", !defaults.isRulesEnabled());
        check("default profiles on", defaults.isProfilesEnabled());
        check("default allow all blocked", defaults.isAllowAllBlockedServers());
        check("default debug command off", !defaults.isDebugCommand());
        check("default signing SIGN", defaults.getSigningMode() == SecuritySettings.SigningMode.SIGN);

        String doc = ConfigCodec.defaultDocument();
        JsonObject root = JsonParser.parseString(doc).getAsJsonObject();
        check("serialized schema version", root.get("schemaVersion").getAsInt() == ConfigCodec.SCHEMA_VERSION);
        check("serialized settings object", root.has("settings"));
        check("serialized profiles object", root.has("profiles"));
        check("dead skippedUpdateVersion absent", !root.getAsJsonObject("settings").has("skippedUpdateVersion"));
        check("dead tamperWarningDismissed absent", !root.getAsJsonObject("settings").has("tamperWarningDismissed"));
        check("alertHintShown kept", root.getAsJsonObject("settings").has("alertHintShown"));

        SecuritySettings copy = new SecuritySettings();
        copy.setMaxPacketsPerSecond(1234);
        copy.setPacketBurstSize(4321);
        copy.setMaxPacketsPerChannel(321);
        copy.setMaxPacketBytes(1_048_576);
        copy.setChannelRateLimitEnabled(false);
        copy.setAdaptiveRateLimitEnabled(false);
        copy.setStripServerPackFonts(true);
        copy.setRulesEnabled(true);
        copy.setProfilesEnabled(false);
        copy.setOnboardingDone(true);
        copy.setTokenWarningShown(true);
        copy.setReduceMotion(true);
        copy.setConfigBackupsEnabled(false);
        copy.setAbuseBlockingEnabled(false);
        copy.setAllowAllBlockedServers(false);
        copy.setBypassNameBan(false);
        copy.setCustomDomains(Set.of("play.example.org", "*.example.net"));
        copy.setWhitelistedMods(Set.of("mod-a", "mod-b"));
        copy.setSigningMode(SecuritySettings.SigningMode.OFF);
        copy.setSpoofAsVanilla(true);
        copy.setPackStripMode(SecuritySettings.StripMode.ALWAYS_ON);
        copy.setButtonPosition(10, 20);
        copy.setAlertHintShown(true);

        String out = ConfigCodec.serialize(copy, new ServerProfiles());
        ConfigCodec.Parsed parsed = ConfigCodec.parse(out);
        SecuritySettings r = parsed.settings;
        check("roundtrip max packets", r.getMaxPacketsPerSecond() == 1234);
        check("roundtrip burst", r.getPacketBurstSize() == 4321);
        check("roundtrip channel limit", r.getMaxPacketsPerChannel() == 321);
        check("roundtrip max packet bytes", r.getMaxPacketBytes() == 1_048_576);
        check("roundtrip channel rate off", !r.isChannelRateLimitEnabled());
        check("roundtrip adaptive off", !r.isAdaptiveRateLimitEnabled());
        check("roundtrip fonts on", r.isStripServerPackFonts());
        check("roundtrip rules on", r.isRulesEnabled());
        check("roundtrip profiles off", !r.isProfilesEnabled());
        check("roundtrip onboarding", r.isOnboardingDone());
        check("roundtrip token warning", r.isTokenWarningShown());
        check("roundtrip reduce motion", r.isReduceMotion());
        check("roundtrip backups off", !r.isConfigBackupsEnabled());
        check("roundtrip abuse off", !r.isAbuseBlockingEnabled());
        check("roundtrip allow all off", !r.isAllowAllBlockedServers());
        check("roundtrip bypass name ban off", !r.isBypassNameBan());
        check("roundtrip domains", r.getCustomDomains().contains("*.example.net") && r.getCustomDomains().contains("play.example.org"));
        check("roundtrip whitelist mods", r.getWhitelistedMods().contains("mod-a") && r.getWhitelistedMods().contains("mod-b"));
        check("roundtrip signing off", r.getSigningMode() == SecuritySettings.SigningMode.OFF);
        check("roundtrip spoof", r.isSpoofAsVanilla());
        check("roundtrip whitelist OFF implied", r.getWhitelistMode() == SecuritySettings.WhitelistMode.OFF);
        check("roundtrip strip mode", r.getPackStripMode() == SecuritySettings.StripMode.ALWAYS_ON);
        check("roundtrip button pos", r.getButtonPosition() != null && r.getButtonPosition()[0] == 10 && r.getButtonPosition()[1] == 20);
        check("roundtrip alert hint", r.isAlertHintShown());
        check("roundtrip not migrated", !parsed.changed());

        check("empty config rejected", throwsFormat(""));
        check("bad json rejected", throwsFormat("{not json"));
        check("json array rejected", throwsFormat("[1,2,3]"));
        check("wrong type rejected", throwsFormat("{\"settings\":{\"maxPacketsPerSecond\":\"lots\"}}"));
        check("future schema rejected", throwsFormat("{\"schemaVersion\":99,\"settings\":{}}"));
        check("null settings rejected", throwsFormat("{\"schemaVersion\":2,\"settings\":5}"));

        check("clamping packets high", clampResult("maxPacketsPerSecond", 9_999_999, "maxPacketsPerSecond", PolicyLimits.DEFAULT_PACKETS_PER_SECOND));
        check("clamping packets low", clampResult("maxPacketsPerSecond", 1, "maxPacketsPerSecond", PolicyLimits.DEFAULT_PACKETS_PER_SECOND));
        check("clamping burst", clampResult("packetBurstSize", 1, "packetBurstSize", PolicyLimits.DEFAULT_BURST_SIZE));
        check("clamping channel", clampResult("maxPacketsPerChannel", 1, "maxPacketsPerChannel", PolicyLimits.DEFAULT_PACKETS_PER_CHANNEL));
        check("clamping bytes", clampResult("maxPacketBytes", 10, "maxPacketBytes", PolicyLimits.DEFAULT_MAX_PACKET_BYTES));
        check("valid custom values kept", clampResult("maxPacketsPerSecond", 777, "maxPacketsPerSecond", 777));
        check("valid domain kept", clampResult("customDomains", "PLAY.Example.ORG", "customDomains", "play.example.org"));
        check("invalid domain dropped", clampResult("customDomains", "bad host", "customDomains", null));

        // Snapshot immutability
        SettingsSnapshot snap = SettingsSnapshot.from(copy);
        copy.setMaxPacketsPerSecond(42);
        check("snapshot does not change", snap.maxPacketsPerSecond == 1234);
        check("snapshot fields", snap.packetBurstSize == 4321 && !snap.channelRateLimitEnabled && snap.rulesEnabled);
    }

    private static boolean clampResult(String inputKey, Object inputValue, String outputKey, Object expected) throws Exception {
        String json;
        if (inputValue instanceof String s) {
            json = "{\"schemaVersion\":2,\"settings\":{\"" + inputKey + "\":[\"" + s + "\"]}}";
        } else {
            json = "{\"schemaVersion\":2,\"settings\":{\"" + inputKey + "\":" + inputValue + "}}";
        }
        ConfigCodec.Parsed parsed = ConfigCodec.parse(json);
        JsonObject settings = parsed.settings.toJson();
        if (expected == null) {
            return settings.getAsJsonArray(outputKey).size() == 0;
        }
        var el = settings.get(outputKey);
        if (el == null) return false;
        if (expected instanceof Integer i) return el.getAsInt() == i;
        if (expected instanceof String s) {
            return el.isJsonArray() && el.getAsJsonArray().size() == 1 && el.getAsJsonArray().get(0).getAsString().equals(s);
        }
        return false;
    }

    private static void testConfigMigrations() throws Exception {
        String v1 = "{\"settings\":{\"spoofBrand\":true,\"customBrand\":\"vanilla\",\"skippedUpdateVersion\":\"1.0.0\",\"tamperWarningDismissed\":true,\"whitelistMode\":\"ON\",\"packStripMode\":\"ON\",\"signingMode\":\"NO_SIGN\",\"fakeAcceptResourcePack\":true,\"showPackAcceptOverlay\":false}}";
        ConfigCodec.Parsed parsed = ConfigCodec.parse(v1);
        check("v1 migrated flag", parsed.migrated);
        check("v1 schema upgraded", parsed.schemaVersion == ConfigCodec.SCHEMA_VERSION);
        check("v1 dead fields removed", !parsed.settings.toJson().has("skippedUpdateVersion")
                && !parsed.settings.toJson().has("tamperWarningDismissed"));
        check("v1 spoofBrand migrated", parsed.settings.isSpoofAsVanilla());
        check("v1 whitelist ON migrated", parsed.settings.getWhitelistMode() == SecuritySettings.WhitelistMode.OFF);
        check("v1 packStrip ON migrated", parsed.settings.getPackStripMode() == SecuritySettings.StripMode.ALWAYS_ON);
        check("v1 signing NO_SIGN migrated", parsed.settings.getSigningMode() == SecuritySettings.SigningMode.OFF);
        check("v1 legacy pack accepts migrated", parsed.settings.getPackStripMode() == SecuritySettings.StripMode.ALWAYS_ON);
        check("v1 notes recorded", !parsed.notes.isEmpty());

        String legacyPack = "{\"schemaVersion\":1,\"settings\":{\"fakeAcceptResourcePack\":true,\"showPackAcceptOverlay\":true}}";
        ConfigCodec.Parsed legacyParsed = ConfigCodec.parse(legacyPack);
        check("legacy ASK migrated", legacyParsed.settings.getPackStripMode() == SecuritySettings.StripMode.ASK);
        check("v0 defaultSettings migrated", ConfigCodec.parse("{\"defaultSettings\":{\"maxPacketsPerSecond\":500}}").settings.getMaxPacketsPerSecond() == 500);

        String incoherent = "{\"schemaVersion\":2,\"settings\":{\"spoofAsVanilla\":true,\"whitelistMode\":\"AUTO\"}}";
        ConfigCodec.Parsed fixed = ConfigCodec.parse(incoherent);
        check("incoherent whitelist forced OFF", fixed.settings.getWhitelistMode() == SecuritySettings.WhitelistMode.OFF);
        check("incoherent corrected flag", fixed.corrected);

        String cleaned = "{\"schemaVersion\":2,\"settings\":{\"customDomains\":[\"bad host\",\"*.ok.org\",\"*.ok.org\"],\"whitelistedMods\":[\"ok\",\"bad mod\\u0000\"]}}";
        ConfigCodec.Parsed cleanParsed = ConfigCodec.parse(cleaned);
        check("bad domain dropped on load", cleanParsed.settings.getCustomDomains().size() == 1
                && cleanParsed.settings.getCustomDomains().contains("*.ok.org"));
        check("bad mod id dropped on load", cleanParsed.settings.getWhitelistedMods().size() == 1);

        // Removing fields should still be valid
        String withDead = "{\"schemaVersion\":2,\"settings\":{\"skippedUpdateVersion\":\"x\",\"tamperWarningDismissed\":true,\"alertHintShown\":true}}";
        ConfigCodec.Parsed dead = ConfigCodec.parse(withDead);
        check("dead fields stripped from v2", dead.migrated && !dead.settings.toJson().has("skippedUpdateVersion"));
        check("alertHintShown preserved", dead.settings.isAlertHintShown());
    }

    private static void testConfigProfilesAndPresets() throws Exception {
        ServerProfiles profiles = new ServerProfiles();
        ServerProfile p = ServerProfile.fromSettings("Anarchy", "*.example.org", new SecuritySettings());
        p.setTranslationProtection(false).setMaxPacketsPerSecond(500).addChannelDeny("mod:bad");
        check("profile put", profiles.put(p));
        check("profile serialized", ConfigCodec.serialize(new SecuritySettings(), profiles).contains("\"match\""));
        ConfigCodec.Parsed parsed = ConfigCodec.parse(ConfigCodec.serialize(new SecuritySettings(), profiles));
        check("profiles roundtrip", parsed.profiles.size() == 1);
        ServerProfile loaded = parsed.profiles.get("Anarchy");
        check("profile match roundtrip", loaded != null && loaded.matchesHost("play.example.org"));
        check("profile override roundtrip", loaded != null && loaded.getTranslationProtection() != null && !loaded.getTranslationProtection());
        check("profile channel deny roundtrip", loaded != null && loaded.getChannelDenylist().contains("mod:bad"));
        check("profile max packets roundtrip", loaded != null && loaded.getMaxPacketsPerSecond() == 500);

        // Presets
        SecuritySettings s = new SecuritySettings();
        s.setCustomDomains(Set.of("my.server.org"));
        SettingsPresets.apply(SettingsPresets.Preset.MAX_PRIVACY, s);
        check("max privacy spoof", s.isSpoofAsVanilla());
        check("max privacy signing off", s.getSigningMode() == SecuritySettings.SigningMode.OFF);
        check("max privacy fonts on", s.isStripServerPackFonts());
        check("max privacy keeps domains", s.getCustomDomains().contains("my.server.org"));
        check("max privacy rate 5000", s.getMaxPacketsPerSecond() == 5000);

        SettingsPresets.apply(SettingsPresets.Preset.COMPATIBILITY, s);
        check("compat spoof off", !s.isSpoofAsVanilla());
        check("compat signing on", s.getSigningMode() == SecuritySettings.SigningMode.SIGN);
        check("compat rate limit off", !s.isPacketRateLimitEnabled());
        check("compat keeps domains", s.getCustomDomains().contains("my.server.org"));

        SettingsPresets.apply(SettingsPresets.Preset.BALANCED, s);
        check("balanced defaults", s.getMaxPacketsPerSecond() == PolicyLimits.DEFAULT_PACKETS_PER_SECOND
                && s.isPacketRateLimitEnabled() && s.getSigningMode() == SecuritySettings.SigningMode.SIGN);

        SecuritySettings before = new SecuritySettings();
        SecuritySettings after = new SecuritySettings();
        SettingsPresets.apply(SettingsPresets.Preset.MAX_PRIVACY, after);
        List<String> diff = SettingsPresets.diff(before, after);
        check("preset diff non-empty", !diff.isEmpty());
        check("preset diff includes spoofAsVanilla", diff.contains("spoofAsVanilla"));
        check("preset describe", "max_privacy".equals(SettingsPresets.describePreset(SettingsPresets.Preset.MAX_PRIVACY)));
    }

    private static void testIpAddresses() {
        String[] v4Private = {"0.0.0.0", "0.1.2.3", "10.0.0.1", "10.255.255.255", "100.64.0.1", "100.127.255.255",
                "127.0.0.1", "127.255.255.254", "169.254.169.254", "172.16.0.1", "172.31.255.255",
                "192.0.0.8", "192.0.2.1", "192.88.99.1", "192.168.1.1", "198.18.0.1", "198.19.255.255",
                "198.51.100.1", "203.0.113.1", "224.0.0.1", "239.255.255.255", "240.0.0.1", "255.255.255.255"};
        for (String ip : v4Private) {
            check("v4 reserved " + ip, IpAddressPolicy.isLocalLiteral(ip));
        }
        String[] v4Public = {"1.1.1.1", "8.8.8.8", "93.184.216.34", "100.63.255.255", "100.128.0.0",
                "172.15.255.255", "172.32.0.0", "192.169.0.1", "198.20.0.1"};
        for (String ip : v4Public) {
            check("v4 public " + ip, !IpAddressPolicy.isLocalLiteral(ip));
        }

        String[] v6Private = {"::", "::1", "::ffff:127.0.0.1", "::ffff:10.0.0.1", "::ffff:192.168.1.1",
                "::127.0.0.1", "64:ff9b::127.0.0.1", "64:ff9b:1::1", "100::1",
                "2001:db8::1", "2002:7f00:1::1", "2002:c0a8:101::1", "fc00::1", "fd12:3456::1",
                "fe80::1", "febf::1", "ff02::1", "[::1]", "::ffff:7f00:1"};
        for (String ip : v6Private) {
            check("v6 reserved " + ip, IpAddressPolicy.isLocalLiteral(ip));
        }
        String[] v6Public = {"2001:4860:4860::8888", "2606:4700:4700::1111", "2002:0808:0808::1",
                "64:ff9b::8.8.8.8", "::ffff:8.8.8.8"};
        for (String ip : v6Public) {
            check("v6 public " + ip, !IpAddressPolicy.isLocalLiteral(ip));
        }
        check("non-literal host not local literal", !IpAddressPolicy.isLocalLiteral("example.com"));
        check("malformed v4 not parsed", IpAddressPolicy.parseV4("1.2.3") == null
                && IpAddressPolicy.parseV4("1.2.3.4.5") == null && IpAddressPolicy.parseV4("256.1.1.1") == null);
        check("malformed v6 not parsed", IpAddressPolicy.parseV6("::::") == null
                && IpAddressPolicy.parseV6("1:2:3:4:5:6:7:8:9") == null && IpAddressPolicy.parseV6("1::2::3") == null);
        check("null bytes reserved", IpAddressPolicy.isLocalOrReserved((byte[]) null));
        check("odd byte length reserved", IpAddressPolicy.isLocalOrReserved(new byte[]{1, 2, 3}));
    }

    private static void testUrlPolicy() {
        check("https allowed", UrlPolicy.isAllowedScheme("https://example.com/pack.zip"));
        check("http allowed", UrlPolicy.isAllowedScheme("http://example.com"));
        check("uppercase scheme allowed", UrlPolicy.isAllowedScheme("HTTPS://example.com"));
        check("file blocked", !UrlPolicy.isAllowedScheme("file:///etc/passwd"));
        check("ftp blocked", !UrlPolicy.isAllowedScheme("ftp://example.com/a"));
        check("jar blocked", !UrlPolicy.isAllowedScheme("jar:file:///x.jar!/"));
        check("data blocked", !UrlPolicy.isAllowedScheme("data:text/plain,hi"));
        check("javascript blocked", !UrlPolicy.isAllowedScheme("javascript:alert(1)"));
        check("control char rejected", !UrlPolicy.isAllowedScheme("http://exa mple.com"));
        check("missing scheme rejected", !UrlPolicy.isAllowedScheme("example.com"));
        check("null rejected", !UrlPolicy.isAllowedScheme(null));
        check("too long rejected", !UrlPolicy.isAllowedScheme("https://example.com/" + "a".repeat(3000)));
        check("scheme extraction", "https".equals(UrlPolicy.scheme("HTTPS://example.com")));
        check("custom scheme set", UrlPolicy.isAllowedScheme("ftp", Set.of("ftp")));
    }

    private static void testDnsCache() {
        AtomicLong now = new AtomicLong(1_000L);
        DnsAnswerCache cache = new DnsAnswerCache(3, 500L, now::get);
        check("dns miss null", cache.get("a.example") == null);
        cache.put("a.example", true);
        check("dns hit local", Boolean.TRUE.equals(cache.get("a.example")));
        cache.put("b.example", false);
        check("dns hit public", Boolean.FALSE.equals(cache.get("b.example")));
        now.addAndGet(499L);
        check("dns still valid before ttl", Boolean.TRUE.equals(cache.get("a.example")));
        now.addAndGet(2L);
        check("dns expired after ttl", cache.get("a.example") == null);
        cache.put("c.example", true);
        cache.put("d.example", true);
        cache.put("e.example", true);
        check("dns bounded size", cache.size() <= 3);
        cache.clear();
        check("dns cleared", cache.size() == 0);
        check("dns null put ignored", ignore(() -> { cache.put(null, true); return cache.size() == 0; }));
        check("dns rejects bad config", throwsIllegal(() -> new DnsAnswerCache(0, 1, System::currentTimeMillis)));
    }

    private static void testComponentPolicy() {
        check("key valid", ComponentPolicy.isTranslationKeyAllowed("gui.ok"));
        check("key null rejected", !ComponentPolicy.isTranslationKeyAllowed(null));
        check("key empty rejected", !ComponentPolicy.isTranslationKeyAllowed(""));
        check("key too long rejected", !ComponentPolicy.isTranslationKeyAllowed("k".repeat(257)));
        check("key max length accepted", ComponentPolicy.isTranslationKeyAllowed("k".repeat(256)));
        check("key control rejected", !ComponentPolicy.isTranslationKeyAllowed("bad\u0001key"));
        check("fallback null allowed", ComponentPolicy.isFallbackAllowed(null));
        check("fallback too long rejected", !ComponentPolicy.isFallbackAllowed("x".repeat(4097)));
        check("fallback control rejected", !ComponentPolicy.isFallbackAllowed("x\u0007y"));
        check("arg count ok", ComponentPolicy.isArgCountAllowed(0) && ComponentPolicy.isArgCountAllowed(64));
        check("arg count rejected", !ComponentPolicy.isArgCountAllowed(-1) && !ComponentPolicy.isArgCountAllowed(65));
        check("shape ok", ComponentPolicy.isComponentShapeAllowed(64, 2048));
        check("shape rejected", !ComponentPolicy.isComponentShapeAllowed(65, 1) && !ComponentPolicy.isComponentShapeAllowed(1, 2049));
        check("string length ok", ComponentPolicy.isComponentStringAllowed("hello") && ComponentPolicy.isComponentStringAllowed(null));
        check("string too long rejected", !ComponentPolicy.isComponentStringAllowed("x".repeat(32_768)));
        check("suggestion ok", ComponentPolicy.isSuggestionAllowed("say hi"));
        check("suggestion control rejected", !ComponentPolicy.isSuggestionAllowed("say\u0000hi"));
    }

    private static void testRedaction() {
        String bearer = "Authorization: Bearer abcDEF123456.xyz-789";
        check("redact bearer", !Redactor.redact(bearer).contains("abcDEF123456") && Redactor.redact(bearer).contains("[REDACTED]"));
        String token = "{\"accessToken\":\"eyJhbGciOiJIUzI1NiJ9.secretpayload.sig\"}";
        check("redact accessToken", !Redactor.redact(token).contains("secretpayload") && Redactor.redact(token).contains("[REDACTED]"));
        String refresh = "refreshToken=refresh-1234567890";
        check("redact refreshToken", !Redactor.redact(refresh).contains("refresh-1234567890"));
        String password = "password=hunter2";
        check("redact password", !Redactor.redact(password).contains("hunter2"));
        String query = "https://example.com/cb?access_token=tok12345&x=1";
        check("redact query token", !Redactor.redact(query).contains("tok12345") && Redactor.redact(query).contains("x=1"));
        String userinfo = "https://user:pass@example.com/a";
        check("redact url userinfo", !Redactor.redact(userinfo).contains("pass"));
        check("redact null", "".equals(Redactor.redact(null)));
        check("redact plain unchanged", "hello world".equals(Redactor.redact("hello world")));
        check("secret detect", Redactor.containsSecret("Bearer abc") && !Redactor.containsSecret("hello"));
        check("mask token hidden", !Redactor.maskToken("supersecret").contains("supersecret"));
        check("mask empty", "(none)".equals(Redactor.maskToken("")));
        String longLine = "x".repeat(5000);
        check("redact truncates", Redactor.redact(longLine).length() < 1200);
        // Every fake token in a list must be removed
        String[] secrets = {"sessionToken=AAAAAAAAAAAA", "client_secret=BBBBBBBBBBBB", "token: CCCCCCCCCCCC",
                "authorization=DDDDDDDDDDDD", "?token=EEEEEEEEEEEE", "secret=FFFFFFFFFFFF"};
        for (String s : secrets) {
            check("redact secret form " + s.substring(0, 4), !Redactor.redact(s).contains(s.substring(s.length() - 8)));
        }
    }

    private static void testAuditLog() {
        AuditLog.clear();
        check("audit empty", AuditLog.size() == 0 && AuditLog.snapshot().isEmpty());
        AuditLog.add(1000L, "SECURITY", "PACKET_RATE_LIMIT", "rule=policy subject=a reason=too fast");
        AuditLog.add(2000L, "WARN", "CHANNEL_VALIDATION", "bad id");
        AuditLog.add(3000L, "SECURITY", "PACKET_RATE_LIMIT", "Authorization: Bearer SECRET123");
        check("audit size", AuditLog.size() == 3);
        check("audit filter level", AuditLog.filter("SECURITY", null).size() == 2);
        check("audit filter category", AuditLog.filter(null, "channel").size() == 1);
        check("audit filter all", AuditLog.filter("ALL", "").size() == 3);
        check("audit redacts on add", !AuditLog.snapshot().get(2).message.contains("SECRET123"));
        String line = AuditLog.snapshot().get(0).format();
        check("audit stable format", line.startsWith("[1970-01-01T00:00:01Z] [SECURITY] [PACKET_RATE_LIMIT] rule=policy"));
        check("audit format sanitizes category", AuditLog.formatLine(0, "warn", "bad cat!", "ok").contains("[badcat]"));
        check("audit format truncates", AuditLog.formatLine(0, "INFO", "x", "y".repeat(5000)).length() < 1200);
        AuditLog.clear();
        check("audit clear", AuditLog.size() == 0);
        for (int i = 0; i < 600; i++) AuditLog.add("INFO", "TEST", "line " + i);
        check("audit bounded", AuditLog.size() == PolicyLimits.MAX_AUDIT_ENTRIES);
        check("audit keeps newest", AuditLog.snapshot().get(AuditLog.size() - 1).message.equals("line 599"));
        AuditLog.clear();
    }

    private static void testAdaptiveLimiter() {
        AtomicLong now = new AtomicLong(0L);
        AdaptiveLimiter limiter = new AdaptiveLimiter(3, 60_000L, 10, now::get);
        check("adaptive normal 1", limiter.recordDrop("a") == AdaptiveLimiter.Level.NORMAL);
        check("adaptive normal 2", limiter.recordDrop("a") == AdaptiveLimiter.Level.NORMAL);
        check("adaptive normal 3", limiter.recordDrop("a") == AdaptiveLimiter.Level.NORMAL);
        check("adaptive elevated 4", limiter.recordDrop("a") == AdaptiveLimiter.Level.ELEVATED);
        check("adaptive other key normal", limiter.recordDrop("b") == AdaptiveLimiter.Level.NORMAL
                && !limiter.isElevated("b"));
        now.addAndGet(59_000L);
        check("adaptive still elevated before quiet", limiter.isElevated("a"));
        now.addAndGet(1_000L);
        check("adaptive resets after quiet", !limiter.isElevated("a"));
        check("adaptive level normal after reset", limiter.level("a", now.get()) == AdaptiveLimiter.Level.NORMAL);
        now.addAndGet(1000L);
        check("adaptive new second resets window", limiter.recordDrop("a") == AdaptiveLimiter.Level.NORMAL);
        check("adaptive unknown key normal", limiter.level("zzz", now.get()) == AdaptiveLimiter.Level.NORMAL);
        for (int i = 0; i < 50; i++) limiter.recordDrop("k" + i);
        check("adaptive bounded keys", limiter.trackedKeys() <= 10);
        limiter.reset();
        check("adaptive reset", limiter.trackedKeys() == 0);
        check("adaptive invalid threshold", throwsIllegal(() -> new AdaptiveLimiter(0, 1, 1, System::currentTimeMillis)));
    }

    private static void testMetrics() {
        SecurityMetrics metrics = new SecurityMetrics();
        check("metrics zero", metrics.getTotalBlocked() == 0 && metrics.getPacketsDropped() == 0);
        metrics.recordBlock("PACKET_RATE_LIMIT");
        metrics.recordBlock("PACKET_RATE_LIMIT");
        metrics.recordBlock("CHANNEL_VALIDATION");
        metrics.recordBlock(null);
        metrics.recordPacketSeen();
        metrics.recordPacketSeen();
        metrics.recordPacketDropped();
        check("metrics total", metrics.getTotalBlocked() == 4);
        check("metrics today", metrics.getBlockedToday(System.currentTimeMillis()) == 4);
        check("metrics module counts", metrics.getModuleCounts().get("PACKET_RATE_LIMIT") == 2
                && metrics.getModuleCounts().get("CHANNEL_VALIDATION") == 1
                && metrics.getModuleCounts().get("general") == 1);
        check("metrics packets", metrics.getPacketsSeen() == 2 && metrics.getPacketsDropped() == 1);
        metrics.reset();
        check("metrics reset", metrics.getTotalBlocked() == 0 && metrics.getPacketsSeen() == 0
                && metrics.getModuleCounts().isEmpty());
    }

    private static void testServerProfiles() {
        check("profile invalid name", throwsIllegal(() -> new ServerProfile("", "example.com")));
        check("profile invalid match", throwsIllegal(() -> new ServerProfile("x", "bad host")));
        check("profile invalid max packets", throwsIllegal(() -> new ServerProfile("x", "example.com").setMaxPacketsPerSecond(1)));
        check("profile wildcard matches base", ServerProfile.matches("*.example.com", "example.com"));
        check("profile wildcard matches sub", ServerProfile.matches("*.example.com", "play.example.com"));
        check("profile wildcard rejects suffix trick", !ServerProfile.matches("*.example.com", "evil-example.com"));
        check("profile exact matches", ServerProfile.matches("play.example.com", "Play.Example.COM."));

        ServerProfiles profiles = new ServerProfiles();
        check("profiles empty", profiles.size() == 0 && profiles.findByHost("example.com") == null);
        check("profiles put wildcard", profiles.put(new ServerProfile("wild", "*.example.com")));
        check("profiles put exact", profiles.put(new ServerProfile("exact", "play.other.org")));
        check("profiles overwrite same name", profiles.put(new ServerProfile("wild", "*.example.org")) && profiles.size() == 2);
        check("profiles match wildcard host", profiles.findByHost("sub.example.org") != null
                && profiles.findByHost("sub.example.org").getName().equals("wild"));
        check("profiles match exact host", profiles.findByHost("play.other.org").getName().equals("exact"));
        check("profiles no match", profiles.findByHost("elsewhere.net") == null);
        check("profiles copy", profiles.copy("wild", "wild-copy") != null && profiles.size() == 3);
        check("profiles copy duplicate name rejected", profiles.copy("wild", "wild-copy").getName().equals("wild-copy"));
        check("profiles copy unknown rejected", profiles.copy("nope", "x") == null);
        check("profiles remove", profiles.remove("wild-copy") && profiles.size() == 2);
        check("profiles remove missing", !profiles.remove("wild-copy"));
        for (int i = 0; i < 100; i++) profiles.put(new ServerProfile("p" + i, "h" + i + ".example.net"));
        check("profiles cap", profiles.size() == PolicyLimits.MAX_PROFILES);

        SecuritySettings target = new SecuritySettings();
        ServerProfile override = new ServerProfile("t", "test.org");
        override.setTranslationProtection(false).setBlockLocalPackUrls(false).setStripModShaders(false)
                .setIsolatePackCache(false).setShowAlerts(false).setShowToasts(false).setSigningOff(true)
                .setDisableTelemetry(false).setPacketRateLimitEnabled(false).setMaxPacketsPerSecond(500)
                .setAbuseBlockingEnabled(false);
        override.applyTo(target);
        check("profile apply translation", !target.isTranslationProtectionEnabled());
        check("profile apply urls", !target.isBlockLocalPackUrls());
        check("profile apply shaders", !target.isStripModShaders());
        check("profile apply cache", !target.isIsolatePackCache());
        check("profile apply alerts", !target.isShowAlerts() && !target.isShowToasts());
        check("profile apply signing", target.getSigningMode() == SecuritySettings.SigningMode.OFF);
        check("profile apply telemetry", !target.isDisableTelemetry());
        check("profile apply rate", !target.isPacketRateLimitEnabled() && target.getMaxPacketsPerSecond() == 500);
        check("profile apply abuse", !target.isAbuseBlockingEnabled());

        ServerProfiles jsonProfiles = ServerProfiles.fromJson(new ServerProfile("x", "example.com").toJson().getAsJsonObject());
        check("profiles from non-object empty", ServerProfiles.fromJson(null).size() == 0);
        ServerProfiles badjson = ServerProfiles.fromJson(com.google.gson.JsonParser.parseString("{\"bad\":5,\"bad2\":{\"match\":\"bad host\"}}"));
        check("profiles bad entries skipped", badjson.size() == 0);
    }

    private static void testRiskWarnings() {
        SecuritySettings s = new SecuritySettings();
        List<RiskWarnings.Warning> warnings = RiskWarnings.evaluate(s);
        check("default warning allow all", warnings.stream().anyMatch(w -> w.id().equals("allowAllBlockedServers")));
        check("default warning spoof off", warnings.stream().anyMatch(w -> w.id().equals("spoofOff")));
        check("no signing warning by default", warnings.stream().noneMatch(w -> w.id().equals("signingOff")));

        check("fix allowlist", RiskWarnings.applyFix(RiskWarnings.FIX_ALLOWLIST_ONLY, s) && !s.isAllowAllBlockedServers());
        check("fix spoof", RiskWarnings.applyFix(RiskWarnings.FIX_ENABLE_SPOOF, s) && s.isSpoofAsVanilla());
        check("fix signing", RiskWarnings.applyFix(RiskWarnings.FIX_SIGNING_ON, s) && s.getSigningMode() == SecuritySettings.SigningMode.SIGN);
        s.setDebugCommand(true);
        check("fix debug off", RiskWarnings.applyFix(RiskWarnings.FIX_DEBUG_OFF, s) && !s.isDebugCommand());
        s.setPacketRateLimitEnabled(false);
        check("warning rate off", RiskWarnings.evaluate(s).stream().anyMatch(w -> w.id().equals("rateLimitOff")));
        check("fix rate on", RiskWarnings.applyFix(RiskWarnings.FIX_RATE_LIMIT_ON, s) && s.isPacketRateLimitEnabled());
        check("fix unknown false", !RiskWarnings.applyFix("nope", s));
        check("warnings null safe", RiskWarnings.evaluate(null).isEmpty());
        check("warning message keys", warnings.get(0).messageKey().startsWith("antimojangplus."));
        s.setSigningMode(SecuritySettings.SigningMode.OFF);
        check("warning signing off", RiskWarnings.evaluate(s).stream().anyMatch(w -> w.id().equals("signingOff")));
    }

    private static void testLocalRules() throws Exception {
        String good = "{\"version\":1,\"rules\":[" +
                "{\"action\":\"deny\",\"target\":\"channel\",\"pattern\":\"mod:*\"}," +
                "{\"action\":\"allow\",\"target\":\"channel\",\"pattern\":\"mod:good\"}," +
                "{\"action\":\"deny\",\"target\":\"host\",\"pattern\":\"*.evil.example\"}," +
                "{\"action\":\"allow\",\"target\":\"packet\",\"pattern\":\"minecraft:custom_payload\"}," +
                "{\"action\":\"deny\",\"target\":\"packet\",\"pattern\":\"*\"}]}";
        LocalRules rules = LocalRules.parse(good);
        check("rules count", rules.all().size() == 5);
        check("rule channel deny wildcard", rules.evaluateChannel("mod:anything") == LocalRules.Decision.DENY);
        check("rule first match wins", rules.evaluateChannel("mod:good") == LocalRules.Decision.DENY);
        check("rule channel other namespace none", rules.evaluateChannel("other:thing") == LocalRules.Decision.NONE);
        check("rule host deny", rules.evaluateHost("x.evil.example") == LocalRules.Decision.DENY);
        check("rule host base deny", rules.evaluateHost("evil.example") == LocalRules.Decision.DENY);
        check("rule host other none", rules.evaluateHost("good.example") == LocalRules.Decision.NONE);
        check("rule packet allow exact", rules.evaluatePacket("minecraft:custom_payload") == LocalRules.Decision.ALLOW);
        check("rule packet deny any", rules.evaluatePacket("minecraft:chat") == LocalRules.Decision.DENY);
        check("rules empty factory", LocalRules.empty().all().isEmpty() && LocalRules.empty().evaluateChannel("a:b") == LocalRules.Decision.NONE);
        check("rules null eval", rules.evaluateChannel(null) == LocalRules.Decision.NONE
                && rules.evaluateHost(null) == LocalRules.Decision.NONE && rules.evaluatePacket(null) == LocalRules.Decision.NONE);

        check("rules reject empty", throwsRule(""));
        check("rules reject bad json", throwsRule("{"));
        check("rules reject root array", throwsRule("[]"));
        check("rules reject unknown top field", throwsRule("{\"version\":1,\"rules\":[],\"extra\":1}"));
        check("rules reject bad version", throwsRule("{\"version\":2,\"rules\":[]}"));
        check("rules reject missing rules", throwsRule("{\"version\":1}"));
        check("rules reject unknown rule field", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"host\",\"pattern\":\"a.com\",\"x\":1}]}"));
        check("rules reject bad action", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"block\",\"target\":\"host\",\"pattern\":\"a.com\"}]}"));
        check("rules reject bad target", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"mod\",\"pattern\":\"a\"}]}"));
        check("rules reject bad channel pattern", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"channel\",\"pattern\":\"no-colon\"}]}"));
        check("rules reject bad host pattern", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"host\",\"pattern\":\"bad host\"}]}"));
        check("rules reject bad wildcard", throwsRule("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"packet\",\"pattern\":\"a*b\"}]}"));
        check("rules reject too many", throwsRule(tooManyRules()));
        check("rules null reject", throwsRule(null));
        check("rules wildcard all channel", LocalRules.parse("{\"version\":1,\"rules\":[{\"action\":\"deny\",\"target\":\"channel\",\"pattern\":\"*\"}]}").evaluateChannel("x:y") == LocalRules.Decision.DENY);
        check("rules exact channel match", LocalRules.parse("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"channel\",\"pattern\":\"mod:path/x\"}]}").evaluateChannel("mod:path/x") == LocalRules.Decision.ALLOW);
    }

    private static String tooManyRules() {
        StringBuilder sb = new StringBuilder("{\"version\":1,\"rules\":[");
        for (int i = 0; i < PolicyLimits.MAX_RULES + 1; i++) {
            if (i > 0) sb.append(',');
            sb.append("{\"action\":\"allow\",\"target\":\"packet\",\"pattern\":\"p").append(i).append("\"}");
        }
        return sb.append("]}").toString();
    }

    private static void testRuleTester() {
        DomainAllowlist.setCustomDomains(List.of("custom.example.org"));
        ServerProfiles profiles = new ServerProfiles();
        profiles.put(new ServerProfile("p", "*.example.net"));
        LocalRules rules;
        try {
            rules = LocalRules.parse("{\"version\":1,\"rules\":[{\"action\":\"allow\",\"target\":\"host\",\"pattern\":\"ruled.example.com\"}]}");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        List<RuleTester.Match> invalid = RuleTester.testHost("bad host", true, profiles, rules);
        check("tester invalid host", invalid.size() == 1 && invalid.get(0).source().equals("invalid"));
        List<RuleTester.Match> builtin = RuleTester.testHost("play.9b9t.org", false, profiles, rules);
        check("tester builtin match", builtin.stream().anyMatch(m -> m.source().equals("allowlist") && !m.pattern().isEmpty()));
        List<RuleTester.Match> allowAll = RuleTester.testHost("anything.example", true, profiles, rules);
        check("tester allow all match", allowAll.stream().anyMatch(m -> m.source().equals("serverAccess")));
        List<RuleTester.Match> profile = RuleTester.testHost("sub.example.net", false, profiles, rules);
        check("tester profile match", profile.stream().anyMatch(m -> m.source().equals("profile") && m.reason().contains("p")));
        List<RuleTester.Match> rule = RuleTester.testHost("ruled.example.com", false, profiles, rules);
        check("tester rule match", rule.stream().anyMatch(m -> m.source().equals("rules") && m.reason().contains("ALLOW")));
        List<RuleTester.Match> custom = RuleTester.testHost("custom.example.org", false, null, null);
        check("tester custom allowlist", custom.stream().anyMatch(m -> m.source().equals("allowlist") && !m.pattern().isEmpty()));
        List<RuleTester.Match> channel = RuleTester.testChannel("mod:thing", profiles, rules);
        check("tester channel valid", channel.stream().anyMatch(m -> m.source().equals("identifier") && m.reason().contains("Valid")));
        List<RuleTester.Match> badChannel = RuleTester.testChannel("Bad Channel", profiles, rules);
        check("tester channel invalid", badChannel.stream().anyMatch(m -> m.reason().contains("Invalid")));
        check("tester empty channel", RuleTester.testChannel("", profiles, rules).get(0).source().equals("invalid"));
        DomainAllowlist.setCustomDomains(null);
    }

    private static void testDiagnostics() {
        String secret = "Bearer SUPER_SECRET_TOKEN_123456";
        String host = "play.secret-host.example";
        String ip = "192.168.10.20";
        List<AuditLog.Entry> log = new ArrayList<>();
        log.add(new AuditLog.Entry(0L, "SECURITY", "PACKET_RATE_LIMIT",
                "blocked " + host + " at " + ip + " " + secret + " https://" + host + "/x?token=abcdef123"));
        String report = DiagnosticsReport.build("1.0.2", "1.21.11", "25",
                Map.of("allowAllBlockedServers", "true", "host", host),
                Map.of("blockedTotal", "5"),
                log);
        check("diagnostics has version", report.contains("mod=1.0.2"));
        check("diagnostics has counters", report.contains("blockedTotal=5"));
        check("diagnostics hides token", !report.contains("SUPER_SECRET_TOKEN_123456") && !report.contains("abcdef123"));
        check("diagnostics hides host", !report.contains("secret-host.example"));
        check("diagnostics hides ip", !report.contains("192.168.10.20"));
        check("diagnostics keeps safe text", report.contains("PACKET_RATE_LIMIT"));
        check("diagnostics caps lines", reportLongLog());
        check("sanitize plain", "hello".equals(DiagnosticsReport.sanitize("hello")));
    }

    private static boolean reportLongLog() {
        List<AuditLog.Entry> log = new ArrayList<>();
        for (int i = 0; i < 150; i++) log.add(new AuditLog.Entry(i, "INFO", "TEST", "event " + i));
        String report = DiagnosticsReport.build("1.0.2", "x", "y", Map.of(), Map.of(), log);
        return !report.contains("event 0\n") && report.contains("event 149");
    }

    private static void testStartupGuard() throws Exception {
        Path dir = Files.createTempDirectory("amjp-startup");
        try {
            StartupGuard.State first = StartupGuard.begin(dir);
            check("startup first run", first.firstRun() && !first.crashDetected());
            check("startup not healthy while running", !StartupGuard.isMarkedHealthy(dir));
            StartupGuard.State second = StartupGuard.begin(dir);
            check("startup crash detected", !second.firstRun() && second.crashDetected());
            StartupGuard.markHealthy(dir);
            check("startup healthy after mark", StartupGuard.isMarkedHealthy(dir));
            StartupGuard.State third = StartupGuard.begin(dir);
            check("startup clean after healthy", !third.firstRun() && !third.crashDetected());
            check("startup null safe", StartupGuard.begin(null).firstRun());
            StartupGuard.markHealthy(null);
            check("startup isHealthy null safe", StartupGuard.isMarkedHealthy(null));
        } finally {
            deleteTree(dir);
        }
    }

    private static void testRotatingLog() throws Exception {
        Path dir = Files.createTempDirectory("amjp-log");
        try {
            RotatingFileLog log = new RotatingFileLog(dir, "security.log", 100, 2, 200);
            for (int i = 0; i < 20; i++) log.log("line-" + i + "-" + "x".repeat(20));
            Path file = dir.resolve("security.log");
            check("log file exists", Files.exists(file));
            check("log file bounded", Files.size(file) <= 100);
            check("log rotation keeps .1", Files.exists(dir.resolve("security.log.1")));
            check("log rotation keeps .2", Files.exists(dir.resolve("security.log.2")));
            check("log rotation drops older", !Files.exists(dir.resolve("security.log.3")));
            check("log tail returns lines", !log.tail(2).isEmpty() && log.tail(2).size() <= 2);
            check("log tail last line newest", log.tail(1).get(0).startsWith("line-19"));
            check("log tail zero", log.tail(0).isEmpty());
            check("log truncates long lines", longLineTest(dir));
            RotatingFileLog noKeep = new RotatingFileLog(dir, "nokeep.log", 20, 0, 100);
            noKeep.log("012345678901234567890123456789");
            check("log keep zero deletes old", noKeep.tail(1).size() == 1);
            check("log invalid config", throwsIllegal(() -> new RotatingFileLog(dir, "x", 0, 1, 1)));
        } finally {
            deleteTree(dir);
        }
    }

    private static boolean longLineTest(Path dir) throws Exception {
        RotatingFileLog log = new RotatingFileLog(dir, "long.log", 10000, 1, 20);
        log.log("abcdefghijklmnopqrstuvwxyz");
        return log.tail(1).get(0).length() == 20;
    }

    private static void testBackups() throws Exception {
        Path dir = Files.createTempDirectory("amjp-backup");
        try {
            Path config = dir.resolve("antimojangplus.json");
            check("backup missing file", !ConfigBackups.backup(config, 3, 1000));
            write(config, "one");
            check("backup creates b1", ConfigBackups.backup(config, 3, 1000) && Files.exists(dir.resolve("antimojangplus.json.bak.1")));
            check("backup identical skipped", !ConfigBackups.backup(config, 3, 1000));
            write(config, "two");
            ConfigBackups.backup(config, 3, 1000);
            write(config, "three");
            ConfigBackups.backup(config, 3, 1000);
            write(config, "four");
            ConfigBackups.backup(config, 3, 1000);
            check("backup newest is four", read(dir.resolve("antimojangplus.json.bak.1")).equals("four"));
            check("backup second is three", read(dir.resolve("antimojangplus.json.bak.2")).equals("three"));
            check("backup third is two", read(dir.resolve("antimojangplus.json.bak.3")).equals("two"));
            check("backup old dropped", !Files.exists(dir.resolve("antimojangplus.json.bak.4")));
            check("backup too large skipped", !ConfigBackups.backup(config, 3, 2));
            check("backup latest present", ConfigBackups.latest(config).isPresent());
            check("backup restore", ConfigBackups.restore(config, ConfigBackups.latest(config).get()));
            check("backup restored content", read(config).equals("four"));
            check("backup restore missing false", !ConfigBackups.restore(config, dir.resolve("nope.bak")));
            ConfigBackups.deleteAll(config);
            check("backup delete all", ConfigBackups.latest(config).isEmpty());
            check("backup null safe", !ConfigBackups.backup(null, 3, 100) && ConfigBackups.latest(null).isEmpty());
        } finally {
            deleteTree(dir);
        }
    }

    private static void testConfigDiff() {
        SecuritySettings a = new SecuritySettings();
        SecuritySettings b = new SecuritySettings();
        check("diff none", ConfigDiff.changedKeys(a.toJson(), b.toJson()).isEmpty());
        b.setMaxPacketsPerSecond(123);
        b.setDebugCommand(true);
        List<String> changed = ConfigDiff.changedKeys(a.toJson(), b.toJson());
        check("diff two keys", changed.size() == 2 && changed.contains("maxPacketsPerSecond") && changed.contains("debugCommand"));
        check("diff sorted", changed.get(0).equals("debugCommand"));
        check("diff null safe", ConfigDiff.changedKeys(null, b.toJson()).isEmpty()
                && ConfigDiff.changedKeys(a.toJson(), null).isEmpty());
        JsonObject copy = ConfigDiff.copy(b.toJson());
        copy.addProperty("debugCommand", false);
        check("diff copy independent", b.toJson().get("debugCommand").getAsBoolean()
                && !copy.get("debugCommand").getAsBoolean());
        check("codec changedSettings", ConfigCodec.changedSettings(a, b).size() == 2);
    }

    private static void testFuzz() {
        // Hostname fuzz: never throws, never accepts control chars
        String[] chars = {"a", "Z", "0", "-", ".", " ", ":", "/", "\\", "@", "[", "]", "*", "é", "\u0000", "?", "%", "_"};
        java.util.Random random = new java.util.Random(12345L);
        int fuzzFailures = 0;
        for (int i = 0; i < 500; i++) {
            StringBuilder sb = new StringBuilder();
            int len = random.nextInt(20);
            for (int j = 0; j < len; j++) sb.append(chars[random.nextInt(chars.length)]);
            String input = sb.toString();
            try {
                String canonical = InputValidator.canonicalHost(input, true);
                if (canonical != null && (canonical.contains(" ") || canonical.contains("\u0000"))) fuzzFailures++;
            } catch (Throwable t) {
                fuzzFailures++;
            }
        }
        check("fuzz hostname no crash 500", fuzzFailures == 0);

        // Identifier fuzz
        int idFailures = 0;
        for (int i = 0; i < 500; i++) {
            StringBuilder sb = new StringBuilder();
            int len = random.nextInt(40);
            for (int j = 0; j < len; j++) sb.append(chars[random.nextInt(chars.length)]);
            try {
                String id = sb.toString();
                if (InputValidator.isValidIdentifier(id)
                        && (id.contains(" ") || id.contains("..") || id.contains("\u0000") || !id.contains(":"))) {
                    idFailures++;
                }
            } catch (Throwable t) {
                idFailures++;
            }
        }
        check("fuzz identifier no crash 500", idFailures == 0);

        // URL fuzz
        int urlFailures = 0;
        for (int i = 0; i < 300; i++) {
            StringBuilder sb = new StringBuilder();
            int len = random.nextInt(30);
            for (int j = 0; j < len; j++) sb.append(chars[random.nextInt(chars.length)]);
            try {
                String u = sb.toString();
                if (UrlPolicy.isAllowedScheme(u) && !(u.toLowerCase().startsWith("http:") || u.toLowerCase().startsWith("https:"))) {
                    urlFailures++;
                }
            } catch (Throwable t) {
                urlFailures++;
            }
        }
        check("fuzz url no crash 300", urlFailures == 0);

        // Redactor fuzz
        int redactFailures = 0;
        String[] pieces = {"token=", "Bearer ", "\"", " ", "abc", "password:", "=", "?access_token=", "/", "@", "\n", "x".repeat(50)};
        for (int i = 0; i < 300; i++) {
            StringBuilder sb = new StringBuilder();
            int len = random.nextInt(12);
            for (int j = 0; j < len; j++) sb.append(pieces[random.nextInt(pieces.length)]);
            try {
                String out = Redactor.redact(sb.toString());
                if (out == null || out.length() > 1200) redactFailures++;
            } catch (Throwable t) {
                redactFailures++;
            }
        }
        check("fuzz redact no crash 300", redactFailures == 0);

        // Local rules fuzz
        int ruleFailures = 0;
        for (int i = 0; i < 200; i++) {
            StringBuilder sb = new StringBuilder();
            int len = random.nextInt(30);
            for (int j = 0; j < len; j++) sb.append(chars[random.nextInt(chars.length)]);
            try {
                LocalRules.parse(sb.toString());
            } catch (LocalRules.RuleParseException expected) {
            } catch (Throwable t) {
                ruleFailures++;
            }
        }
        check("fuzz rules no crash 200", ruleFailures == 0);
    }

    private static boolean throwsIllegal(Runnable runnable) {
        try {
            runnable.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }

    private static boolean ignore(java.util.function.BooleanSupplier supplier) {
        try {
            return supplier.getAsBoolean();
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean throwsFormat(String content) {
        try {
            ConfigCodec.parse(content);
            return false;
        } catch (ConfigCodec.ConfigFormatException e) {
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean throwsRule(String content) {
        try {
            LocalRules.parse(content);
            return false;
        } catch (LocalRules.RuleParseException e) {
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void write(Path path, String value) throws Exception {
        Files.writeString(path, value, StandardCharsets.UTF_8);
    }

    private static String read(Path path) throws Exception {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static void deleteTree(Path dir) throws Exception {
        if (dir == null || !Files.exists(dir)) return;
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            });
        }
    }
}
