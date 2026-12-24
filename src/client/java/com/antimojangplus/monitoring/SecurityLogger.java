package com.antimojangplus.monitoring;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.policy.AuditLog;
import com.antimojangplus.core.policy.PolicyLimits;
import com.antimojangplus.core.policy.Redactor;
import com.antimojangplus.core.policy.RotatingFileLog;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/**
 * Central security logger with severity levels, secret redaction, an in-memory
 * audit ring and a rotating file log.
 *
 * <p>Line format is stable: {@code [ISO-UTC] [LEVEL] [category] message}.
 * Access/refresh/session tokens, Authorization headers, passwords and secrets
 * are always masked, even if a caller passes one by mistake.</p>
 */
public final class SecurityLogger {

    public enum Level {
        INFO, WARN, ERROR, SECURITY
    }

    private static volatile RotatingFileLog fileLog;
    private static volatile boolean fileLogFailed = false;

    private SecurityLogger() {}

    public static String redact(String message) {
        return Redactor.redact(message);
    }

    public static String format(Level level, String category, String message) {
        return AuditLog.formatLine(System.currentTimeMillis(),
                level == null ? "INFO" : level.name(),
                category,
                message);
    }

    private static void emit(Level level, String category, String message) {
        long now = System.currentTimeMillis();
        String line = AuditLog.formatLine(now, level.name(), category, message);
        AuditLog.add(now, level.name(), category, message);
        writeFile(line);
        switch (level) {
            case INFO -> AntiMojangPlus.LOGGER.info(line);
            case WARN -> AntiMojangPlus.LOGGER.warn(line);
            case ERROR -> AntiMojangPlus.LOGGER.error(line);
            case SECURITY -> AntiMojangPlus.LOGGER.warn(line);
        }
    }

    private static RotatingFileLog fileLog() {
        if (fileLog == null && !fileLogFailed) {
            synchronized (SecurityLogger.class) {
                if (fileLog == null && !fileLogFailed) {
                    try {
                        Path dir = FabricLoader.getInstance().getConfigDir().resolve("antimojangplus-logs");
                        fileLog = new RotatingFileLog(dir, "security.log",
                                PolicyLimits.LOG_FILE_MAX_BYTES, PolicyLimits.LOG_FILE_KEEP,
                                PolicyLimits.LOG_LINE_MAX_LENGTH);
                    } catch (Throwable ignored) {
                        fileLogFailed = true;
                    }
                }
            }
        }
        return fileLog;
    }

    private static void writeFile(String line) {
        if (!logEnabled(Level.INFO)) return;
        RotatingFileLog log = fileLog();
        if (log != null) log.log(line);
    }

    public static void info(String category, String message) {
        if (logEnabled(Level.INFO)) emit(Level.INFO, category, message);
    }

    public static void warn(String category, String message) {
        if (logEnabled(Level.WARN)) emit(Level.WARN, category, message);
    }

    public static void security(String category, String message) {
        if (logEnabled(Level.SECURITY)) emit(Level.SECURITY, category, message);
    }

    public static void error(String category, String message) {
        emit(Level.ERROR, category, message);
    }

    /** Stable block line: module, rule, subject and short reason (SEC-13). */
    public static void block(String module, String rule, String subject, String reason) {
        if (!logEnabled(Level.SECURITY)) return;
        String message = "rule=" + safe(rule) + " subject=" + safe(subject) + " reason=" + safe(reason);
        emit(Level.SECURITY, module, message);
    }

    private static String safe(String value) {
        if (value == null) return "";
        String out = Redactor.redact(value).replace('\n', ' ').replace('\r', ' ');
        return out.length() > 256 ? out.substring(0, 256) + "..." : out;
    }

    private static boolean logEnabled(Level level) {
        if (level == Level.ERROR) return true;
        try {
            return com.antimojangplus.core.config.SecurityConfig.getInstance().isLogDetections();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
