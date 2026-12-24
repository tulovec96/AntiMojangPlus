package com.antimojangplus.core.policy;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * In-memory bounded audit log used by the in-game log viewer (UI-02, SEC-13).
 * Every entry is already redacted. Line format is stable:
 * {@code [ISO-UTC] [LEVEL] [category] message}.
 */
public final class AuditLog {

    public static final class Entry {
        public final long timestampMs;
        public final String level;
        public final String category;
        public final String message;

        public Entry(long timestampMs, String level, String category, String message) {
            this.timestampMs = timestampMs;
            this.level = level;
            this.category = category;
            this.message = message;
        }

        public String format() {
            return formatLine(timestampMs, level, category, message);
        }
    }

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
    private static final Object LOCK = new Object();

    private AuditLog() {}

    /** Stable, redacted log line format. */
    public static String formatLine(long timestampMs, String level, String category, String message) {
        String safeLevel = level == null ? "INFO" : level.toUpperCase(Locale.ROOT);
        String safeCategory = category == null ? "general" : category.replaceAll("[^A-Za-z0-9_.-]", "");
        if (safeCategory.isEmpty()) safeCategory = "general";
        String ts = Instant.ofEpochMilli(timestampMs).toString();
        String safeMessage = InputSanitizer.truncate(Redactor.redact(message == null ? "" : message),
                PolicyLimits.LOG_LINE_MAX_LENGTH);
        return "[" + ts + "] [" + safeLevel + "] [" + safeCategory + "] " + safeMessage;
    }

    public static void add(String level, String category, String message) {
        add(System.currentTimeMillis(), level, category, message);
    }

    public static void add(long timestampMs, String level, String category, String message) {
        String safeCategory = category == null ? "general" : category.replaceAll("[^A-Za-z0-9_.-]", "");
        if (safeCategory.isEmpty()) safeCategory = "general";
        String safeLevel = level == null ? "INFO" : level.toUpperCase(Locale.ROOT);
        String safeMessage = InputSanitizer.truncate(Redactor.redact(message == null ? "" : message),
                PolicyLimits.LOG_LINE_MAX_LENGTH);
        synchronized (LOCK) {
            ENTRIES.addLast(new Entry(timestampMs, safeLevel, safeCategory, safeMessage));
            while (ENTRIES.size() > PolicyLimits.MAX_AUDIT_ENTRIES) {
                ENTRIES.removeFirst();
            }
        }
    }

    public static List<Entry> snapshot() {
        synchronized (LOCK) {
            return new ArrayList<>(ENTRIES);
        }
    }

    public static List<Entry> filter(String level, String categoryContains) {
        List<Entry> out = new ArrayList<>();
        String levelFilter = level == null || level.equalsIgnoreCase("ALL") ? null : level.toUpperCase(Locale.ROOT);
        String cat = categoryContains == null || categoryContains.isEmpty()
                ? null : categoryContains.toLowerCase(Locale.ROOT);
        for (Entry e : snapshot()) {
            if (levelFilter != null && !levelFilter.equals(e.level)) continue;
            if (cat != null && !e.category.toLowerCase(Locale.ROOT).contains(cat)) continue;
            out.add(e);
        }
        return out;
    }

    public static void clear() {
        synchronized (LOCK) {
            ENTRIES.clear();
        }
    }

    public static int size() {
        synchronized (LOCK) {
            return ENTRIES.size();
        }
    }
}
