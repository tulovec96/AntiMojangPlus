import com.antimojangplus.core.security.SecurityDecision;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.monitoring.AbuseTracker;
import com.antimojangplus.network.RateLimiter;
import com.antimojangplus.permissions.PermissionService;
import com.antimojangplus.server_access.DomainAllowlist;
import com.antimojangplus.utilities.InputValidator;

import java.util.List;
import java.util.Set;

/**
 * Standalone unit tests for the pure-Java security core of AntiMojangPlus.
 * Hand-rolled runner (no external test dependency). Run with tests/run-tests.sh.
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

    public static void main(String[] args) {
        testInputValidator();
        testDomainAllowlist();
        testRateLimiter();
        testAbuseTracker();
        testPermissionService();
        testModuleMetadata();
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

        check("host valid", "example.com".equals(InputValidator.canonicalHost("EXAMPLE.com", false)));
        check("host wildcard valid", "*.example.com".equals(InputValidator.canonicalHost("*.Example.COM", true)));
        check("host wildcard rejected when disabled", InputValidator.canonicalHost("*.example.com", false) == null);
        check("host port valid", "example.com".equals(InputValidator.canonicalHost("example.com:25565", false)));
        check("host bad port", InputValidator.canonicalHost("example.com:99999", false) == null);
        check("host space rejected", InputValidator.canonicalHost("exa mple.com", false) == null);
        check("host control rejected", InputValidator.canonicalHost("exa\u0000mple.com", false) == null);
        check("host too long rejected", InputValidator.canonicalHost("a".repeat(300) + ".com", false) == null);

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

        // Cap entries
        String[] many = new String[400];
        for (int i = 0; i < many.length; i++) many[i] = "host" + i + ".example.com";
        DomainAllowlist.setCustomDomains(List.of(many));
        check("custom cap enforced", DomainAllowlist.getCustomDomains().size() == DomainAllowlist.MAX_CUSTOM_ENTRIES);
        check("entry past cap not allowed", !DomainAllowlist.contains("host399.example.com"));

        // Always fail closed for null / malformed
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

        RateLimiter bounded = new RateLimiter(1, 1, 3);
        for (int i = 0; i < 10; i++) bounded.tryAcquire("k" + i);
        check("rate limiter key cap", bounded.trackedKeys() <= 3);

        check("rate limiter rejects invalid config", throwsIllegal(() -> new RateLimiter(0, 1, 1)));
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

        AbuseTracker bounded = new AbuseTracker(1, 1000, 3);
        for (int i = 0; i < 10; i++) bounded.record("s" + i, 0);
        check("abuse subject cap", bounded.trackedSubjects() <= 3);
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

    private static boolean throwsIllegal(Runnable runnable) {
        try {
            runnable.run();
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
    }
}
