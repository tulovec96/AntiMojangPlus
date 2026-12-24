package com.antimojangplus.core.policy;

import com.antimojangplus.AntiMojangPlus;
import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Clipboard helper that copies sensitive text and clears it after 30 seconds
 * if the clipboard still holds the same value (PRIV-03).
 */
public final class ClipboardGuard {
    private ClipboardGuard() {}

    public static final long AUTO_CLEAR_SECONDS = 30L;

    public static void copySensitive(String text) {
        if (text == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> {
            try {
                mc.keyboardHandler.setClipboard(text);
            } catch (Throwable t) {
                AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Clipboard copy failed: {}", t.getMessage());
                return;
            }
            CompletableFuture.delayedExecutor(AUTO_CLEAR_SECONDS, TimeUnit.SECONDS).execute(() -> mc.execute(() -> {
                try {
                    if (text.equals(mc.keyboardHandler.getClipboard())) {
                        mc.keyboardHandler.setClipboard("");
                    }
                } catch (Throwable ignored) {
                }
            }));
        });
    }
}
