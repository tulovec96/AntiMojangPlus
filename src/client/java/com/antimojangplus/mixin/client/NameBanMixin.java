package com.antimojangplus.mixin.client;

import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Name-ban bypass merged from No-Chat-Restrictions. When enabled, the client
 * does not treat a locally cached profile name as banned. This is a local UI
 * control only and does not change server-side enforcement.
 */
@Mixin(Minecraft.class)
public class NameBanMixin {

    @Inject(method = "isNameBanned", at = @At("HEAD"), cancellable = true)
    private void antimojangplus$bypassNameBan(CallbackInfoReturnable<Boolean> cir) {
        if (!SecurityManager.getInstance().isModuleEnabled(SecurityModule.NAME_BAN_BYPASS)) return;
        try {
            if (SecurityConfig.getInstance().isBypassNameBan()) {
                cir.setReturnValue(false);
            }
        } catch (Throwable ignored) {
            // Fail secure: keep vanilla behaviour.
        }
    }
}
