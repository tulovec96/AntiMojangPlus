package com.antimojangplus.core.policy;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Small bounded cache for DNS classification results (SEC-05, PERF-03).
 * Entries expire after a short TTL so a DNS rebinding cannot rely on stale answers.
 */
public final class DnsAnswerCache {

    private static final class CacheEntry {
        final boolean local;
        final long expiresAtMs;

        CacheEntry(boolean local, long expiresAtMs) {
            this.local = local;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private final int maxEntries;
    private final long ttlMs;
    private final LongSupplier clockMs;
    private final Map<String, CacheEntry> entries;

    public DnsAnswerCache(int maxEntries, long ttlMs, LongSupplier clockMs) {
        if (maxEntries <= 0) throw new IllegalArgumentException("maxEntries must be > 0");
        if (ttlMs <= 0) throw new IllegalArgumentException("ttlMs must be > 0");
        this.maxEntries = maxEntries;
        this.ttlMs = ttlMs;
        this.clockMs = clockMs == null ? System::currentTimeMillis : clockMs;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                return size() > DnsAnswerCache.this.maxEntries;
            }
        };
    }

    /** Returns cached classification, or null when absent/expired. */
    public synchronized Boolean get(String host) {
        if (host == null) return null;
        CacheEntry entry = entries.get(host);
        if (entry == null) return null;
        if (clockMs.getAsLong() >= entry.expiresAtMs) {
            entries.remove(host);
            return null;
        }
        return entry.local;
    }

    public synchronized void put(String host, boolean local) {
        if (host == null) return;
        entries.put(host, new CacheEntry(local, clockMs.getAsLong() + ttlMs));
    }

    public synchronized int size() {
        return entries.size();
    }

    public synchronized void clear() {
        entries.clear();
    }

    public int maxEntries() {
        return maxEntries;
    }

    public long ttlMs() {
        return ttlMs;
    }
}
