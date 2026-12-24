package com.antimojangplus.core.security;

/**
 * Small holder for safe-mode state (FUT-01).
 * Auto-activation happens when the previous launch did not shut down cleanly.
 */
public final class SafeModeState {
    private static volatile boolean autoActivated = false;

    private SafeModeState() {}

    public static boolean wasAutoActivated() {
        return autoActivated;
    }

    public static void setAutoActivated(boolean value) {
        autoActivated = value;
    }

    public static void clear() {
        autoActivated = false;
        SecurityManager manager = SecurityManager.getInstance();
        if ("safe-mode".equals(manager.getPauseReason())) {
            manager.setPaused(false, "");
        }
    }
}
