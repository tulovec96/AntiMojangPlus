package com.antimojangplus.core.policy;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Redacted diagnostics export for bug reports (UI-06, NET-08).
 * Contains counts, versions and recent redacted log lines only. No tokens,
 * hostnames, URLs or IP addresses survive sanitization.
 */
public final class DiagnosticsReport {
    private DiagnosticsReport() {}

    private static final Pattern URL = Pattern.compile("(?i)\\bhttps?://[^\\s]+");
    private static final Pattern IPV4 = Pattern.compile("\\b\\d{1,3}(?:\\.\\d{1,3}){3}\\b");
    private static final Pattern HOSTNAME = Pattern.compile("\\b(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}\\b");

    public static String sanitize(String input) {
        if (input == null) return "";
        String out = Redactor.redact(input);
        out = URL.matcher(out).replaceAll("[url]");
        out = IPV4.matcher(out).replaceAll("[ip]");
        out = HOSTNAME.matcher(out).replaceAll("[host]");
        return out;
    }

    public static String build(String modVersion, String minecraftVersion, String javaVersion,
            Map<String, String> settingsSummary, Map<String, String> counters, List<AuditLog.Entry> logTail) {
        StringBuilder sb = new StringBuilder();
        sb.append("AntiMojangPlus diagnostics\n");
        sb.append("mod=").append(sanitize(modVersion)).append('\n');
        sb.append("minecraft=").append(sanitize(minecraftVersion)).append('\n');
        sb.append("java=").append(sanitize(javaVersion)).append('\n');
        sb.append("schema=").append(PolicyLimits.CONFIG_SCHEMA_VERSION).append('\n');
        sb.append("\n[settings]\n");
        if (settingsSummary != null) {
            for (Map.Entry<String, String> e : settingsSummary.entrySet()) {
                sb.append(e.getKey()).append('=').append(sanitize(e.getValue())).append('\n');
            }
        }
        sb.append("\n[counters]\n");
        if (counters != null) {
            for (Map.Entry<String, String> e : counters.entrySet()) {
                sb.append(e.getKey()).append('=').append(sanitize(e.getValue())).append('\n');
            }
        }
        sb.append("\n[recent events]\n");
        if (logTail != null) {
            int start = Math.max(0, logTail.size() - PolicyLimits.MAX_DIAGNOSTIC_LOG_LINES);
            for (int i = start; i < logTail.size(); i++) {
                sb.append(sanitize(logTail.get(i).format())).append('\n');
            }
        }
        return sb.toString();
    }
}
