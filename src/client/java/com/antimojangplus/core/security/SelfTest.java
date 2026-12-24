package com.antimojangplus.core.security;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.config.ConfigCodec;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.policy.DnsAnswerCache;
import com.antimojangplus.exploit_prevention.SecurityFromPacketAccess;
import com.antimojangplus.network.RateLimiter;
import com.antimojangplus.server_access.DomainAllowlist;
import com.antimojangplus.utilities.LocalAddressUtil;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Runtime startup self-test (SEC-02, UI-03).
 * Checks mixin application, config validity, module state and core helpers.
 */
public final class SelfTest {

    public enum Status {
        PASS, WARN, FAIL
    }

    public record Item(String name, Status status, String detail) {}

    public static final class Report {
        public final List<Item> items;
        public final long startupMs;

        Report(List<Item> items, long startupMs) {
            this.items = items;
            this.startupMs = startupMs;
        }

        public int passed() {
            int n = 0;
            for (Item i : items) if (i.status == Status.PASS) n++;
            return n;
        }

        public int warned() {
            int n = 0;
            for (Item i : items) if (i.status == Status.WARN) n++;
            return n;
        }

        public int failed() {
            int n = 0;
            for (Item i : items) if (i.status == Status.FAIL) n++;
            return n;
        }

        public boolean ok() {
            return failed() == 0;
        }
    }

    private static volatile Report lastReport;
    private static volatile long lastStartupMs = 0L;

    private SelfTest() {}

    public static void setStartupMs(long ms) {
        lastStartupMs = ms;
    }

    public static Report getLastReport() {
        Report report = lastReport;
        return report == null ? run() : report;
    }

    public static Report run() {
        List<Item> items = new ArrayList<>();
        SecurityConfig config;
        try {
            config = SecurityConfig.getInstance();
        } catch (Throwable t) {
            items.add(new Item("config", Status.FAIL, "config could not load: " + t.getClass().getSimpleName()));
            Report report = new Report(items, lastStartupMs);
            lastReport = report;
            return report;
        }

        items.add(new Item("config", Status.PASS,
                "schema v" + ConfigCodec.SCHEMA_VERSION + ", profiles=" + config.getProfiles().size()));

        boolean translatableApplied;
        try {
            translatableApplied = SecurityFromPacketAccess.class.isAssignableFrom(TranslatableContents.class)
                    && SecurityFromPacketAccess.class.isAssignableFrom(KeybindContents.class);
        } catch (Throwable t) {
            translatableApplied = false;
        }
        items.add(new Item("mixin.translation", translatableApplied ? Status.PASS : Status.FAIL,
                translatableApplied ? "applied" : "not applied (target class missing or mixin failed)"));

        boolean httpApplied = classExists("com.antimojangplus.mixin.client.HttpUtilMixin");
        items.add(new Item("mixin.resourcepack", httpApplied ? Status.PASS : Status.WARN,
                httpApplied ? "present" : "missing"));
        boolean blockedApplied = classExists("com.antimojangplus.mixin.client.BlockedServersMixin");
        items.add(new Item("mixin.blockedservers", blockedApplied ? Status.PASS : Status.WARN,
                blockedApplied ? "present" : "missing"));

        SecurityManager manager = SecurityManager.getInstance();
        int enabledModules = 0;
        for (SecurityModule module : SecurityModule.values()) {
            if (manager.isModuleEnabled(module)) enabledModules++;
        }
        items.add(new Item("modules", Status.PASS,
                enabledModules + "/" + SecurityModule.values().length + " active"
                        + (manager.isPaused() ? " (paused: " + manager.getPauseReason() + ")" : "")));
        if (manager.isPaused()) {
            items.add(new Item("runtime.pause", Status.WARN, "protections paused: " + manager.getPauseReason()));
        }

        // Rate limiter smoke check
        boolean rateOk;
        try {
            RateLimiter limiter = new RateLimiter(2, 0.0001, 4);
            rateOk = limiter.tryAcquire("a") && limiter.tryAcquire("a") && !limiter.tryAcquire("a");
        } catch (Throwable t) {
            rateOk = false;
        }
        items.add(new Item("rateLimiter", rateOk ? Status.PASS : Status.FAIL, rateOk ? "bounded bucket ok" : "failed"));

        boolean allowlistOk;
        try {
            allowlistOk = DomainAllowlist.contains("play.9b9t.org")
                    && !DomainAllowlist.contains("not a host")
                    && !DomainAllowlist.contains("http://9b9t.org");
        } catch (Throwable t) {
            allowlistOk = false;
        }
        items.add(new Item("domainAllowlist", allowlistOk ? Status.PASS : Status.FAIL,
                allowlistOk ? "built-ins ok, invalid rejected" : "failed"));

        boolean dnsOk;
        try {
            DnsAnswerCache cache = new DnsAnswerCache(4, 1000L, System::currentTimeMillis);
            cache.put("self-test", true);
            dnsOk = Boolean.TRUE.equals(cache.get("self-test"));
            cache.clear();
            dnsOk = dnsOk && cache.size() == 0;
        } catch (Throwable t) {
            dnsOk = false;
        }
        items.add(new Item("dnsCache", dnsOk ? Status.PASS : Status.FAIL, dnsOk ? "ttl cache ok" : "failed"));

        items.add(new Item("profiles", config.getProfiles().size() > 0 ? Status.PASS : Status.PASS,
                "stored=" + config.getProfiles().size()
                        + (config.getActiveProfileName() != null ? ", active=" + config.getActiveProfileName() : "")));
        if (config.getSnapshot().rulesEnabled) {
            items.add(new Item("localRules", config.getLocalRules().all().isEmpty() ? Status.WARN : Status.PASS,
                    "loaded=" + config.getLocalRules().all().size()));
        }
        if (LocalAddressUtil.isLocalLiteral("127.0.0.1") && LocalAddressUtil.isLocalLiteral("::1")) {
            items.add(new Item("addressPolicy", Status.PASS, "loopback classified"));
        } else {
            items.add(new Item("addressPolicy", Status.FAIL, "loopback classification failed"));
        }

        Report report = new Report(items, lastStartupMs);
        lastReport = report;
        return report;
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Log one stable line per check at startup. */
    public static Report runAndLog() {
        Report report = run();
        AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Self-test: passed={} failed={} warnings={} startup={}ms",
                report.passed(), report.failed(), report.warned(), report.startupMs);
        for (Item item : report.items) {
            AntiMojangPlus.LOGGER.info("[AntiMojangPlus] Self-test [{}] {}: {}",
                    item.status().name(), item.name(), item.detail());
        }
        return report;
    }
}
