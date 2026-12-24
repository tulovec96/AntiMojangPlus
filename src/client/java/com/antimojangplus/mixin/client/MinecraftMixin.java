package com.antimojangplus.mixin.client;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.config.SecurityConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Core Minecraft client hooks for telemetry blocking.
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {

    @Inject(method = "allowsTelemetry", at = @At("HEAD"), cancellable = true)
    private void antimojangplus$disableTelemetry(CallbackInfoReturnable<Boolean> info) {
        if (SecurityConfig.getInstance().shouldDisableTelemetry()) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Blocking telemetry");
            info.setReturnValue(false);
        }
    }
}
