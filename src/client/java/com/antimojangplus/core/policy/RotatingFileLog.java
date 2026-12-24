package com.antimojangplus.core.policy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Small rotating file log for security events (UI-05).
 * Total disk use is bounded by {@code maxBytes * (keep + 1)}.
 */
public final class RotatingFileLog {

    private final Path directory;
    private final String fileName;
    private final long maxBytes;
    private final int keep;
    private final int maxLineLength;

    public RotatingFileLog(Path directory, String fileName, long maxBytes, int keep, int maxLineLength) {
        if (directory == null || fileName == null || fileName.isEmpty()) throw new IllegalArgumentException("invalid log target");
        if (maxBytes <= 0) throw new IllegalArgumentException("maxBytes must be > 0");
        if (keep < 0) throw new IllegalArgumentException("keep must be >= 0");
        if (maxLineLength <= 0) throw new IllegalArgumentException("maxLineLength must be > 0");
        this.directory = directory;
        this.fileName = fileName;
        this.maxBytes = maxBytes;
        this.keep = keep;
        this.maxLineLength = maxLineLength;
    }

    public synchronized void log(String line) {
        if (line == null) return;
        String safe = line.length() > maxLineLength ? line.substring(0, maxLineLength) : line;
        String data = safe + "\n";
        Path file = directory.resolve(fileName);
        try {
            Files.createDirectories(directory);
            long size = Files.exists(file) ? Files.size(file) : 0L;
            if (size > 0 && size + data.getBytes(StandardCharsets.UTF_8).length > maxBytes) {
                rotate(file);
            }
            Files.writeString(file, data, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException ignored) {
            // Logging must never break gameplay.
        }
    }

    private void rotate(Path file) throws IOException {
        if (keep == 0) {
            Files.deleteIfExists(file);
            return;
        }
        Files.deleteIfExists(directory.resolve(fileName + "." + keep));
        for (int i = keep - 1; i >= 1; i--) {
            Path from = directory.resolve(fileName + "." + i);
            Path to = directory.resolve(fileName + "." + (i + 1));
            if (Files.exists(from)) {
                Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.move(file, directory.resolve(fileName + ".1"), StandardCopyOption.REPLACE_EXISTING);
    }

    public synchronized List<String> tail(int lines) {
        if (lines <= 0) return Collections.emptyList();
        Path file = directory.resolve(fileName);
        if (!Files.exists(file)) return Collections.emptyList();
        try {
            List<String> all = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            int from = Math.max(0, all.size() - lines);
            return all.subList(from, all.size());
        } catch (IOException | RuntimeException e) {
            return Collections.emptyList();
        }
    }

    public Path file() {
        return directory.resolve(fileName);
    }

    public long maxBytes() {
        return maxBytes;
    }
}
