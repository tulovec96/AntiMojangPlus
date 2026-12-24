package com.antimojangplus.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.config.SecuritySettings;
import com.antimojangplus.exploit_prevention.SecurityFromPacketAccess;
import com.antimojangplus.exploit_prevention.TranslationProtectionHandler;
import com.antimojangplus.exploit_prevention.TranslationProtectionHandler.InterceptionType;
import com.antimojangplus.core.policy.ComponentPolicy;
import com.antimojangplus.monitoring.SecurityLogger;
import com.antimojangplus.permissions.ModRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

/**
 * Intercepts TranslatableContents to block mod translation resolution at the call site.
 *
 * Uses @WrapOperation on Language.getOrDefault() calls inside decompose() rather than
 * intercepting at the callee (ClientLanguage). This ensures protection fires regardless
 * of which Language implementation is active.
 *
 * Behavior by mode:
 * - VANILLA: Block all non-vanilla, non-resourcepack keys
 * - FABRIC: Block non-vanilla, non-resourcepack, non-whitelisted keys
 */
@Mixin(TranslatableContents.class)
public abstract class TranslatableContentsMixin implements SecurityFromPacketAccess {

    @Shadow @Final private String key;
    @Shadow @Final private String fallback;

    @Unique
    private boolean antimojangplus$fromPacket = false;

    @Unique
    private boolean antimojangplus$reported = false;

    @Unique
    private boolean antimojangplus$silent = false;

    @Override
    public void antimojangplus$setFromPacket() {
        this.antimojangplus$fromPacket = true;
    }

    @Override
    public void antimojangplus$setSilent() {
        this.antimojangplus$silent = true;
    }

    /** Sentinel value indicating the original call should proceed. */
    @Unique
    private static final String OPSEC_ALLOW_ORIGINAL = "\0__antimojangplus_allow__";

    /**
     * Wrap the single-arg Language.getOrDefault(String) call inside decompose().
     * This is called when fallback is null (vanilla behavior falls back to the key itself).
     */
    @WrapOperation(
        method = "decompose",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;getOrDefault(Ljava/lang/String;)Ljava/lang/String;")
    )
    private String antimojangplus$wrapGetOrDefault(Language instance, String id, Operation<String> original) {
        String result = antimojangplus$handleTranslationLookup(id, id);
        if (result == OPSEC_ALLOW_ORIGINAL) {
            return original.call(instance, id);
        }
        return result;
    }

    /**
     * Wrap the two-arg Language.getOrDefault(String, String) call inside decompose().
     * This is called when fallback is non-null.
     */
    @WrapOperation(
        method = "decompose",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/locale/Language;getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;")
    )
    private String antimojangplus$wrapGetOrDefaultWithFallback(Language instance, String keyArg, String defaultValue, Operation<String> original) {
        String result = antimojangplus$handleTranslationLookup(keyArg, defaultValue);
        if (result == OPSEC_ALLOW_ORIGINAL) {
            return original.call(instance, keyArg, defaultValue);
        }
        return result;
    }

    /**
     * Shared handler for translation lookup interception.
     * Returns either a replacement value (blocked/fabricated) or the sentinel
     * {@link #OPSEC_ALLOW_ORIGINAL} to indicate the original call should proceed.
     *
     * @param translationKey the translation key being looked up
     * @param defaultValue   the fallback value if blocked (key itself for single-arg, fallback for two-arg)
     * @return replacement value, or {@link #OPSEC_ALLOW_ORIGINAL} to call through
     */
    @Unique
    private String antimojangplus$handleTranslationLookup(String translationKey, String defaultValue) {
        // Not from a packet or in singleplayer — allow normal resolution
        if (!this.antimojangplus$fromPacket || Minecraft.getInstance().hasSingleplayerServer()) {
            return OPSEC_ALLOW_ORIGINAL;
        }

        if (ModRegistry.isVanillaTranslationKey(translationKey)) {
            antimojangplus$reportPassthrough(translationKey, defaultValue);
            return OPSEC_ALLOW_ORIGINAL;
        }

        // In exploit context — always notify header (cooldown prevents spam)
        TranslationProtectionHandler.notifyExploitDetected();

        // Reject oversized keys/fallbacks before any lookup (SEC-06).
        if (!ComponentPolicy.isTranslationKeyAllowed(translationKey)
                || !ComponentPolicy.isFallbackAllowed(defaultValue)) {
            TranslationProtectionHandler.notifyExploitDetected();
            SecurityLogger.security("TRANSLATION_KEY_PROTECTION",
                    "component limit: oversized translation key or fallback rejected");
            return ComponentPolicy.isFallbackAllowed(defaultValue) ? defaultValue : "";
        }

        SecurityConfig config = SecurityConfig.getInstance();
        SecuritySettings settings = config.getEffectiveSettings();

        // If protection is disabled, still log but allow resolution
        if (!config.isTranslationProtectionEnabled()) {
            String realValue = antimojangplus$getRealTranslation(translationKey, defaultValue);
            TranslationProtectionHandler.sendDetailDebug(InterceptionType.TRANSLATION, translationKey, realValue, realValue);
            TranslationProtectionHandler.logDetection(InterceptionType.TRANSLATION, translationKey, realValue, realValue);
            return OPSEC_ALLOW_ORIGINAL;
        }

        // VANILLA MODE: Block all mod keys
        if (settings.isVanillaMode()) {
            String blockedValue = antimojangplus$getBlockedValue(translationKey, defaultValue);
            antimojangplus$logBlocked(translationKey, blockedValue);
            return blockedValue;
        }

        // FABRIC MODE: Allow whitelisted mod keys, block others
        if (settings.isFabricMode()) {
            if (ModRegistry.isWhitelistedTranslationKey(translationKey)) {
                antimojangplus$reportPassthrough(translationKey, defaultValue);
                return OPSEC_ALLOW_ORIGINAL;
            }
            String blockedValue = antimojangplus$getBlockedValue(translationKey, defaultValue);
            antimojangplus$logBlocked(translationKey, blockedValue);
            return blockedValue;
        }

        // Fallback: Use whitelist behavior
        if (ModRegistry.isWhitelistedTranslationKey(translationKey)) {
            antimojangplus$reportPassthrough(translationKey, defaultValue);
            return OPSEC_ALLOW_ORIGINAL;
        }
        String blockedValue = antimojangplus$getBlockedValue(translationKey, defaultValue);
        antimojangplus$logBlocked(translationKey, blockedValue);
        return blockedValue;
    }

    /**
     * Log detection when a mod translation key is blocked.
     * Gets the real translation value by directly accessing storage for accurate logging.
     */
    @Unique
    private void antimojangplus$logBlocked(String translationKey, String defaultValue) {
        if (antimojangplus$silent || antimojangplus$reported) return;
        antimojangplus$reported = true;
        String originalValue = antimojangplus$getRealTranslation(translationKey, defaultValue);

        if (!originalValue.equals(defaultValue)) {
            TranslationProtectionHandler.sendDetail(InterceptionType.TRANSLATION, translationKey, originalValue, defaultValue);
        } else {
            TranslationProtectionHandler.sendDetailDebug(InterceptionType.TRANSLATION, translationKey, originalValue, defaultValue);
        }
        TranslationProtectionHandler.logDetection(InterceptionType.TRANSLATION, translationKey, originalValue, defaultValue);
    }

    /** Pack-defined value when present (independent of storage merge order), else {@code defaultValue}. */
    @Unique
    private String antimojangplus$getBlockedValue(String translationKey, String defaultValue) {
        String packValue = ModRegistry.getServerPackTranslation(translationKey);
        return packValue != null ? packValue : defaultValue;
    }

    /** Report a vanilla/whitelisted passthrough — chat detail and console log in debug mode only. */
    @Unique
    private void antimojangplus$reportPassthrough(String translationKey, String defaultValue) {
        if (!SecurityConfig.getInstance().isDebugAlerts()) return;
        String realValue = antimojangplus$getRealTranslation(translationKey, defaultValue);
        TranslationProtectionHandler.sendDetailDebug(InterceptionType.TRANSLATION, translationKey, realValue, realValue);
        TranslationProtectionHandler.logDetection(InterceptionType.TRANSLATION, translationKey, realValue, realValue);
    }

    /**
     * Get the real translation value by directly accessing ClientLanguage's storage map.
     * Uses {@link ClientLanguageAccessor} to bypass our interception.
     */
    @Unique
    private String antimojangplus$getRealTranslation(String translationKey, String defaultValue) {
        try {
            Language lang = Language.getInstance();
            if (lang instanceof ClientLanguageAccessor accessor) {
                Map<String, String> storage = accessor.antimojangplus$getStorage();
                String value = storage.get(translationKey);
                return value != null ? value : defaultValue;
            }
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Failed to get real translation for key '{}': {}",
                    translationKey, e.getMessage());
        }
        return defaultValue;
    }
}
