package com.antimojangplus.mixin.client;

import com.mojang.patchy.BlockedServers;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.security.SecurityManager;
import com.antimojangplus.core.security.SecurityModule;
import com.antimojangplus.server_access.DomainAllowlist;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the local, offline server allowlist to the client-side blocked-server
 * check. Merged from AnarchyMod's BlockedServersMixin. When
 * {@code allowAllBlockedServers} is true (default), every server on Mojang's
 * blocked list is allowed.
 */
@Mixin(BlockedServers.class)
public class BlockedServersMixin {

    @Inject(method = "isBlockedServerHostName", at = @At("RETURN"), cancellable = true, remap = false)
    public void antimojangplus$allowListedServer(String server, CallbackInfoReturnable<Boolean> cir) {
        if (!SecurityManager.getInstance().isModuleEnabled(SecurityModule.SERVER_DOMAIN_ALLOWLIST)) return;
        if (!Boolean.TRUE.equals(cir.getReturnValue())) return;
        if (SecurityConfig.getInstance().isAllowAllBlockedServers() || DomainAllowlist.contains(server)) {
            cir.setReturnValue(false);
        }
    }
}
