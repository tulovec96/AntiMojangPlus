package com.antimojangplus.monitoring;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.utilities.InputValidator;

import java.util.regex.Pattern;

/**
 * Central security logger with severity levels and secret redaction.
 *
 * <p>All timestamps use ISO-8601 UTC. Log lines never include access/refresh
 * tokens, session tokens or Authorization header values. The redaction patterns
 * are defensive: even if a caller passes a token by mistake, it is masked.</p>
 */
public final class SecurityLogger {

    public enum Level {
        INFO, WARN, ERROR, SECURITY
    }

    private static final Pattern BEARER = Pattern.compile("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+");
    private static final Pattern TOKEN_FIELD = Pattern.compile(
            "(?i)(\"?(?:accessToken|refreshToken|sessionToken|token|authorization|password|secret)\"?\\s*[:=]\\s*\"?)([^\"\\s,}]+)");
    private static final int MAX_MESSAGE_LENGTH = 1024;

    private SecurityLogger() {}

    public static String redact(String message) {
        if (message == null) return "";
        String out = BEARER.matcher(message).replaceAll("$1[REDACTED]");
        out = TOKEN_FIELD.matcher(out).replaceAll("$1[REDACTED]");
        return InputValidator.truncate(out, MAX_MESSAGE_LENGTH);
    }

    public static String format(Level level, String category, String message) {
        String safeCategory = category == null ? "general" : category.replaceAll("[^A-Za-z0-9_.-]", "");
        String ts = java.time.Instant.now().toString();
        return "[" + ts + "] [" + level.name() + "] [" + safeCategory + "] " + redact(message);
    }

    public static void info(String category, String message) {
        String line = format(Level.INFO, category, message);
        if (logEnabled(Level.INFO)) AntiMojangPlus.LOGGER.info(line);
    }

    public static void warn(String category, String message) {
        String line = format(Level.WARN, category, message);
        if (logEnabled(Level.WARN)) AntiMojangPlus.LOGGER.warn(line);
    }

    public static void security(String category, String message) {
        String line = format(Level.SECURITY, category, message);
        if (logEnabled(Level.SECURITY)) AntiMojangPlus.LOGGER.warn(line);
    }

    public static void error(String category, String message) {
        String line = format(Level.ERROR, category, message);
        if (logEnabled(Level.ERROR)) AntiMojangPlus.LOGGER.error(line);
    }

    private static boolean logEnabled(Level level) {
        try {
            return com.antimojangplus.core.config.SecurityConfig.getInstance().isLogDetections() || level == Level.ERROR;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
