package com.antimojangplus.core.policy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Optional;

/**
 * Config backup rotation (CFG-07). Keeps the last N backups, each capped in size.
 */
public final class ConfigBackups {
    private ConfigBackups() {}

    public static final String SUFFIX = ".bak.";

    /** Copy the current config into the rotation. Returns true when a new backup was written. */
    public static boolean backup(Path config, int keep, long maxBytes) {
        if (config == null || !Files.exists(config)) return false;
        if (keep <= 0) return false;
        try {
            long size = Files.size(config);
            if (size <= 0 || size > maxBytes) return false;
            byte[] current = Files.readAllBytes(config);
            Path newest = config.resolveSibling(config.getFileName() + SUFFIX + 1);
            if (Files.exists(newest) && Arrays.equals(current, Files.readAllBytes(newest))) {
                return false;
            }
            Files.deleteIfExists(config.resolveSibling(config.getFileName() + SUFFIX + keep));
            for (int i = keep - 1; i >= 1; i--) {
                Path from = config.resolveSibling(config.getFileName() + SUFFIX + i);
                Path to = config.resolveSibling(config.getFileName() + SUFFIX + (i + 1));
                if (Files.exists(from)) {
                    Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            Files.copy(config, newest, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public static Optional<Path> latest(Path config) {
        if (config == null) return Optional.empty();
        for (int i = 1; i <= 10; i++) {
            Path candidate = config.resolveSibling(config.getFileName() + SUFFIX + i);
            if (Files.exists(candidate)) return Optional.of(candidate);
        }
        return Optional.empty();
    }

    /** Restore a backup over the config file. Returns false on any I/O error. */
    public static boolean restore(Path config, Path backup) {
        if (config == null || backup == null || !Files.exists(backup)) return false;
        try {
            Path temp = config.resolveSibling(config.getFileName() + ".restore.tmp");
            Files.copy(backup, temp, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temp, config, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temp, config, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public static void deleteAll(Path config) {
        if (config == null) return;
        for (int i = 1; i <= 10; i++) {
            try {
                Files.deleteIfExists(config.resolveSibling(config.getFileName() + SUFFIX + i));
            } catch (IOException | RuntimeException ignored) {
            }
        }
    }
}
