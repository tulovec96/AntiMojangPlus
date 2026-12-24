package com.antimojangplus.monitoring;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tracks repeated violations per subject (mod, channel, packet type) inside a
 * fixed time window. Bounded map to prevent memory exhaustion. Never applies an
 * automatic destructive punishment: callers decide a configurable response.
 */
public final class AbuseTracker {

    public enum Response {
        ALLOW,
        LOG_ONLY,
        THROTTLE
    }

    private static final class SubjectEntry {
        int count;
        long windowStartMs;

        SubjectEntry(long now) {
            this.windowStartMs = now;
        }
    }

    private final int threshold;
    private final long windowMs;
    private final int maxSubjects;
    private final Map<String, SubjectEntry> subjects;

    public AbuseTracker(int threshold, long windowMs, int maxSubjects) {
        if (threshold <= 0) throw new IllegalArgumentException("threshold must be > 0");
        if (windowMs <= 0) throw new IllegalArgumentException("windowMs must be > 0");
        if (maxSubjects <= 0) throw new IllegalArgumentException("maxSubjects must be > 0");
        this.threshold = threshold;
        this.windowMs = windowMs;
        this.maxSubjects = maxSubjects;
        this.subjects = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, SubjectEntry> eldest) {
                return size() > AbuseTracker.this.maxSubjects;
            }
        };
    }

    /** Record one violation and return the current repeated-violation response. */
    public synchronized Response record(String subject, long nowMs) {
        return record(subject, nowMs, true);
    }

    public synchronized Response record(String subject, long nowMs, boolean blockingEnabled) {
        if (subject == null) subject = "unknown";
        SubjectEntry entry = subjects.get(subject);
        if (entry == null || nowMs - entry.windowStartMs > windowMs || nowMs < entry.windowStartMs) {
            entry = new SubjectEntry(nowMs);
            subjects.put(subject, entry);
        }
        if (entry.count < Integer.MAX_VALUE) entry.count++;
        if (entry.count < threshold) return Response.ALLOW;
        return blockingEnabled ? Response.THROTTLE : Response.LOG_ONLY;
    }

    public synchronized int count(String subject) {
        SubjectEntry entry = subjects.get(subject);
        return entry == null ? 0 : entry.count;
    }

    public synchronized void reset() {
        subjects.clear();
    }

    public synchronized int trackedSubjects() {
        return subjects.size();
    }
}
