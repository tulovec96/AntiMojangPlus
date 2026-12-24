package com.antimojangplus.core.policy;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Adaptive rate limit state (NET-03).
 *
 * <p>Tracks drops per key (one packet type or channel) in one-second windows. When a
 * single key drops more than the threshold in a second, the key is marked elevated so
 * callers can raise the log level for that key only. An elevated key resets after
 * 60 seconds without a drop. The map is bounded to avoid memory growth.</p>
 */
public final class AdaptiveLimiter {

    public enum Level {
        NORMAL,
        ELEVATED
    }

    private static final class State {
        long windowSecond;
        int dropsInWindow;
        long lastDropMs;
        boolean elevated;
    }

    private final int thresholdPerSecond;
    private final long quietResetMs;
    private final int maxKeys;
    private final LongSupplier clockMs;
    private final Map<String, State> states;

    public AdaptiveLimiter(int thresholdPerSecond, long quietResetMs, int maxKeys, LongSupplier clockMs) {
        if (thresholdPerSecond <= 0) throw new IllegalArgumentException("threshold must be > 0");
        if (quietResetMs <= 0) throw new IllegalArgumentException("quietResetMs must be > 0");
        if (maxKeys <= 0) throw new IllegalArgumentException("maxKeys must be > 0");
        this.thresholdPerSecond = thresholdPerSecond;
        this.quietResetMs = quietResetMs;
        this.maxKeys = maxKeys;
        this.clockMs = clockMs == null ? System::currentTimeMillis : clockMs;
        this.states = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, State> eldest) {
                return size() > AdaptiveLimiter.this.maxKeys;
            }
        };
    }

    /** Record one drop for the key and return the resulting level for that key. */
    public synchronized Level recordDrop(String key) {
        if (key == null) key = "unknown";
        long now = clockMs.getAsLong();
        State s = states.get(key);
        if (s == null) {
            s = new State();
            s.windowSecond = now / 1000L;
            states.put(key, s);
        }
        long second = now / 1000L;
        if (second != s.windowSecond) {
            s.windowSecond = second;
            s.dropsInWindow = 0;
        }
        if (s.dropsInWindow < Integer.MAX_VALUE) s.dropsInWindow++;
        s.lastDropMs = now;
        if (s.dropsInWindow > thresholdPerSecond) {
            s.elevated = true;
        }
        return s.elevated ? Level.ELEVATED : Level.NORMAL;
    }

    /** Current level for a key; expires elevated state after the quiet period. */
    public synchronized Level level(String key, long nowMs) {
        State s = states.get(key);
        if (s == null) return Level.NORMAL;
        if (s.elevated && nowMs - s.lastDropMs >= quietResetMs) {
            s.elevated = false;
            s.dropsInWindow = 0;
        }
        return s.elevated ? Level.ELEVATED : Level.NORMAL;
    }

    public synchronized boolean isElevated(String key) {
        return level(key, clockMs.getAsLong()) == Level.ELEVATED;
    }

    public synchronized int trackedKeys() {
        return states.size();
    }

    public synchronized void reset() {
        states.clear();
    }
}
