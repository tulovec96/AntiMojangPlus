package com.antimojangplus.core.policy;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Local-only counters for the dashboard (NET-04, UI-01, FUT-08).
 * Counters survive server switches until the user clears them.
 */
public final class SecurityMetrics {
    private final AtomicLong totalBlocked = new AtomicLong();
    private final AtomicLong packetsSeen = new AtomicLong();
    private final AtomicLong packetsDropped = new AtomicLong();
    private final Map<String, AtomicLong> byModule = new ConcurrentHashMap<>();
    private volatile long dayEpoch = Long.MIN_VALUE;
    private final AtomicLong todayBlocked = new AtomicLong();

    public void recordBlock(String module) {
        long now = System.currentTimeMillis();
        long day = now / 86_400_000L;
        if (day != dayEpoch) {
            synchronized (this) {
                if (day != dayEpoch) {
                    dayEpoch = day;
                    todayBlocked.set(0);
                }
            }
        }
        todayBlocked.incrementAndGet();
        totalBlocked.incrementAndGet();
        String key = module == null || module.isEmpty() ? "general" : module;
        byModule.computeIfAbsent(key, k -> new AtomicLong()).incrementAndGet();
        if (byModule.size() > 64) {
            byModule.remove(key);
        }
    }

    public void recordPacketSeen() {
        packetsSeen.incrementAndGet();
    }

    public void recordPacketDropped() {
        packetsDropped.incrementAndGet();
    }

    public long getTotalBlocked() {
        return totalBlocked.get();
    }

    public long getBlockedToday(long nowMs) {
        long day = nowMs / 86_400_000L;
        if (day != dayEpoch) return 0L;
        return todayBlocked.get();
    }

    public long getPacketsSeen() {
        return packetsSeen.get();
    }

    public long getPacketsDropped() {
        return packetsDropped.get();
    }

    public Map<String, Long> getModuleCounts() {
        Map<String, Long> out = new TreeMap<>();
        for (Map.Entry<String, AtomicLong> e : byModule.entrySet()) {
            out.put(e.getKey(), e.getValue().get());
        }
        return Collections.unmodifiableMap(out);
    }

    public void reset() {
        totalBlocked.set(0);
        todayBlocked.set(0);
        dayEpoch = Long.MIN_VALUE;
        packetsSeen.set(0);
        packetsDropped.set(0);
        byModule.clear();
    }
}
