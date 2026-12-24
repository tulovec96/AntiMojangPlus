package com.antimojangplus.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * Thread-safe, bounded token-bucket rate limiter keyed by an arbitrary string.
 * The map size is capped so an attacker cannot force unbounded memory growth by
 * sending unlimited distinct keys. Capacity and refill rate are configurable and
 * the clock can be injected for deterministic tests.
 */
public final class RateLimiter {

    private static final class Bucket {
        double tokens;
        long lastRefillNanos;

        Bucket(double tokens, long now) {
            this.tokens = tokens;
            this.lastRefillNanos = now;
        }
    }

    private final double capacity;
    private final double refillPerSecond;
    private final int maxKeys;
    private final Map<String, Bucket> buckets;
    private final AtomicLong denied = new AtomicLong();
    private final LongSupplier clockNanos;

    public RateLimiter(double capacity, double refillPerSecond, int maxKeys) {
        this(capacity, refillPerSecond, maxKeys, System::nanoTime);
    }

    public RateLimiter(double capacity, double refillPerSecond, int maxKeys, LongSupplier clockNanos) {
        if (capacity <= 0 || refillPerSecond <= 0) throw new IllegalArgumentException("capacity/refill must be > 0");
        if (maxKeys <= 0) throw new IllegalArgumentException("maxKeys must be > 0");
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
        this.maxKeys = maxKeys;
        this.clockNanos = clockNanos == null ? System::nanoTime : clockNanos;
        this.buckets = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Bucket> eldest) {
                return size() > RateLimiter.this.maxKeys;
            }
        };
    }

    /** Try to consume one token for the key. Returns false when rate limited. */
    public synchronized boolean tryAcquire(String key) {
        if (key == null) key = "null";
        long now = clockNanos.getAsLong();
        Bucket bucket = buckets.get(key);
        if (bucket == null) {
            bucket = new Bucket(capacity, now);
            buckets.put(key, bucket);
        } else {
            double elapsedSeconds = Math.max(0L, now - bucket.lastRefillNanos) / 1_000_000_000.0;
            bucket.tokens = Math.min(capacity, bucket.tokens + elapsedSeconds * refillPerSecond);
            bucket.lastRefillNanos = now;
        }
        if (bucket.tokens >= 1.0) {
            bucket.tokens -= 1.0;
            return true;
        }
        denied.incrementAndGet();
        return false;
    }

    public long getDeniedCount() {
        return denied.get();
    }

    public double getCapacity() {
        return capacity;
    }

    public double getRefillPerSecond() {
        return refillPerSecond;
    }

    public int getMaxKeys() {
        return maxKeys;
    }

    public synchronized void reset() {
        buckets.clear();
        denied.set(0);
    }

    public synchronized int trackedKeys() {
        return buckets.size();
    }
}
