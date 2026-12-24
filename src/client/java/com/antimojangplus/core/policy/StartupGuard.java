package com.antimojangplus.core.policy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Simple startup marker for safe mode (FUT-01).
 *
 * <p>At start the file is marked "starting". A clean shutdown marks it "healthy".
 * If the next start finds "starting", the previous run ended without a clean
 * shutdown and the caller can offer or enable safe mode.</p>
 */
public final class StartupGuard {
    private StartupGuard() {}

    public static final String FILE_NAME = "antimojangplus.state";
    private static final String STARTING = "starting\n";
    private static final String HEALTHY = "healthy\n";

    public record State(boolean firstRun, boolean crashDetected) {}

    public static State begin(Path configDir) {
        if (configDir == null) return new State(true, false);
        Path file = configDir.resolve(FILE_NAME);
        boolean firstRun = !Files.exists(file);
        boolean crash = false;
        if (!firstRun) {
            try {
                String content = Files.readString(file, StandardCharsets.UTF_8).trim();
                crash = STARTING.trim().equals(content);
            } catch (IOException | RuntimeException e) {
                crash = true;
            }
        }
        try {
            Files.createDirectories(configDir);
            Files.writeString(file, STARTING, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
            // Safe mode is best effort if the config folder is read-only.
        }
        return new State(firstRun, crash);
    }

    public static void markHealthy(Path configDir) {
        if (configDir == null) return;
        try {
            Files.createDirectories(configDir);
            Files.writeString(configDir.resolve(FILE_NAME), HEALTHY, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ignored) {
        }
    }

    public static boolean isMarkedHealthy(Path configDir) {
        if (configDir == null) return true;
        try {
            Path file = configDir.resolve(FILE_NAME);
            return !Files.exists(file)
                    || HEALTHY.trim().equals(Files.readString(file, StandardCharsets.UTF_8).trim());
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
