package com.antimojangplus.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.config.SecuritySettings;
import com.antimojangplus.exploit_prevention.SecurityFromPacketAccess;
import com.antimojangplus.exploit_prevention.TranslationProtectionHandler;
import com.antimojangplus.exploit_prevention.TranslationProtectionHandler.InterceptionType;
import com.antimojangplus.permissions.ModRegistry;
import com.antimojangplus.utilities.KeybindDefaults;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

/**
 * Intercepts keybind resolution to protect user privacy.
 *
 * Uses packet-origin tagging to only protect content from network packets:
 * - Normal mod UI / client-created content: Allow normal resolution
 * - Server-sent packets (multiplayer): Protect by returning cached defaults or raw key names
 *
 * Whitelist priority:
 * 1. Vanilla keybinds - Return cached default value
 * 2. Whitelisted mod keybinds - Allow resolution (per user whitelist config)
 * 3. Mod/Unknown keybinds - Return raw key name
 *
 * This prevents servers from detecting:
 * 1. User's custom keybind settings (vanilla keybinds)
 * 2. Installed mods (mod keybinds with any naming convention)
 *
 * Note: Some mods use non-standard keybind names (e.g., "gui.xaero_toggle_slime"
 * instead of "key.xaero.toggle_slime"). We protect ALL keybinds regardless of
 * naming convention since anything in KeybindContents is a keybind by definition.
 */
@Mixin(KeybindContents.class)
public class KeybindContentsMixin implements SecurityFromPacketAccess {

    @Shadow @Final
    private String name;

    @Unique
    private boolean antimojangplus$fromPacket = false;

    @Unique
    private Object antimojangplus$cachedBlocked = null;

    @Unique
    private boolean antimojangplus$reported = false;

    @Override
    public void antimojangplus$setFromPacket() {
        this.antimojangplus$fromPacket = true;
    }

    /**
     * Context-aware keybind interception. Never resolves what we're going to block —
     * only calls original.call() for passthrough cases. Blocked keybinds read the
     * real value through {@link #antimojangplus$readKeybindDisplay()} for logging only.
     */
    @WrapOperation(
        method = "getNestedComponent",
        at = @At(value = "INVOKE", target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;")
    )
    private Object antimojangplus$interceptKeybind(Supplier<?> supplier, Operation<Object> original) {
        if (!this.antimojangplus$fromPacket || Minecraft.getInstance().hasSingleplayerServer()) {
            return original.call(supplier);
        }
        if (antimojangplus$cachedBlocked != null) {
            return antimojangplus$cachedBlocked;
        }

        SecurityConfig config = SecurityConfig.getInstance();
        SecuritySettings settings = config.getEffectiveSettings();

        if (ModRegistry.isWhitelistedKeybind(name)) {
            if (SecurityConfig.getInstance().isDebugAlerts()) {
                String displayValue = antimojangplus$readKeybindDisplay();
                TranslationProtectionHandler.sendDetailDebug(InterceptionType.KEYBIND, name, displayValue, displayValue);
                TranslationProtectionHandler.logDetection(InterceptionType.KEYBIND, name, displayValue, displayValue);
            }
            return original.call(supplier);
        }

        // Vanilla keybind with fake defaults disabled — passthrough
        if (KeybindDefaults.hasDefault(name) && !settings.isFakeDefaultKeybinds()) {
            Object originalResult = original.call(supplier);
            if (SecurityConfig.getInstance().isDebugAlerts()) {
                String originalValue = originalResult instanceof Component c ? c.getString()
                    : originalResult != null ? originalResult.toString() : name;
                TranslationProtectionHandler.sendDetailDebug(InterceptionType.KEYBIND, name, originalValue, originalValue);
                TranslationProtectionHandler.logDetection(InterceptionType.KEYBIND, name, originalValue, originalValue);
            }
            return originalResult;
        }

        TranslationProtectionHandler.notifyExploitDetected();

        // Protection disabled — passthrough with logging
        if (!config.isTranslationProtectionEnabled()) {
            Object originalResult = original.call(supplier);
            String originalValue = originalResult instanceof Component c ? c.getString()
                : originalResult != null ? originalResult.toString() : name;
            TranslationProtectionHandler.sendDetailDebug(InterceptionType.KEYBIND, name, originalValue, originalValue);
            TranslationProtectionHandler.logDetection(InterceptionType.KEYBIND, name, originalValue, originalValue);
            return originalResult;
        }

        // Vanilla keybind with fake defaults enabled — spoof
        if (KeybindDefaults.hasDefault(name)) {
            String spoofedValue = KeybindDefaults.getDefault(name);
            antimojangplus$logBlocked(name, spoofedValue);
            Component literal = Component.literal(spoofedValue);
            antimojangplus$cachedBlocked = literal;
            return literal;
        }

        // Return a marked Component.translatable so the translation pipeline
        // runs: server-pack keys re-resolve to pack value (matches vanilla
        // echo), mod keys block at the Language.getOrDefault call site.
        // Mark silent so the downstream translation path doesn't double-log
        // what we already reported here.
        String realValue = antimojangplus$readKeybindDisplay();
        String packValue = ModRegistry.getServerPackTranslation(name);
        String spoofed = packValue != null ? packValue : name;
        antimojangplus$reportBlocked(name, realValue, spoofed);
        Component replacement = Component.translatable(name);
        if (replacement.getContents() instanceof SecurityFromPacketAccess access) {
            access.antimojangplus$setFromPacket();
            access.antimojangplus$setSilent();
        }
        antimojangplus$cachedBlocked = replacement;
        return replacement;
    }

    @Unique
    private void antimojangplus$logBlocked(String keybindName, String spoofedValue) {
        antimojangplus$reportBlocked(keybindName, antimojangplus$readKeybindDisplay(), spoofedValue);
    }

    @Unique
    private void antimojangplus$reportBlocked(String keybindName, String realValue, String spoofedValue) {
        if (antimojangplus$reported) return;
        antimojangplus$reported = true;
        if (!realValue.equals(spoofedValue)) {
            TranslationProtectionHandler.sendDetail(InterceptionType.KEYBIND, keybindName, realValue, spoofedValue);
        } else {
            TranslationProtectionHandler.sendDetailDebug(InterceptionType.KEYBIND, keybindName, realValue, spoofedValue);
        }
        TranslationProtectionHandler.logDetection(InterceptionType.KEYBIND, keybindName, realValue, spoofedValue);
    }

    /**
     * Read the keybind's current display value via {@link KeyMapping#createNameSupplier},
     * bypassing the Supplier chain in {@code getNestedComponent()}.
     * Keybind equivalent of TranslatableContentsMixin's {@code antimojangplus$getRealTranslation()}.
     */
    @Unique
    private String antimojangplus$readKeybindDisplay() {
        try {
            Component display = KeyMapping.createNameSupplier(name).get();
            if (display != null) {
                return display.getString();
            }
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Failed to read keybind '{}': {}", name, e.getMessage());
        }
        return name;
    }
}
