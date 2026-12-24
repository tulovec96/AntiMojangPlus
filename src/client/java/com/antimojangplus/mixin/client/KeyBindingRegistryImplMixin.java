package com.antimojangplus.mixin.client;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.permissions.ModIdResolver;
import com.antimojangplus.permissions.ModRegistry;
//? if >=26.3 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingContext;
import net.fabricmc.fabric.impl.client.keymapping.KeyMappingRegistryImpl;
*/
//?} elif >=26.1 {
/*import net.fabricmc.fabric.impl.client.keymapping.KeyMappingRegistryImpl;
*/
//?} else {
import net.fabricmc.fabric.impl.client.keybinding.KeyBindingRegistryImpl;
//?}
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin to track keybinds registered by mods via Fabric API.
 * Records which mod registered each keybind for whitelist support.
 */
//? if >=26.1 {
/*@Mixin(value = KeyMappingRegistryImpl.class, remap = false)*/
//?} else {
@Mixin(value = KeyBindingRegistryImpl.class, remap = false)
//?}
public class KeyBindingRegistryImplMixin {
    
    @Unique
    private static boolean antimojangplus$loggedOnce = false;
    
    /**
     * Track mod keybind registration with mod ID.
     */
    //? if >=26.3 {
    /*@Inject(method = "registerKeyMapping(Lnet/minecraft/client/KeyMapping;)Lnet/minecraft/client/KeyMapping;", at = @At("RETURN"), require = 0)
    private static void antimojangplus$onKeybindRegister(KeyMapping keyBinding, CallbackInfoReturnable<KeyMapping> cir) {
        antimojangplus$recordKeybind(keyBinding);
    }

    @Inject(method = "registerKeyMapping(Lnet/minecraft/client/KeyMapping;Lnet/fabricmc/fabric/api/client/keymapping/v1/KeyMappingContext;)Lnet/minecraft/client/KeyMapping;", at = @At("RETURN"), require = 0)
    private static void antimojangplus$onKeybindRegisterWithContext(KeyMapping keyBinding, KeyMappingContext context, CallbackInfoReturnable<KeyMapping> cir) {
        antimojangplus$recordKeybind(keyBinding);
    }*/
    //?} elif >=26.1 {
    /*@Inject(method = "registerKeyMapping", at = @At("RETURN"))
    private static void antimojangplus$onKeybindRegister(KeyMapping keyBinding, CallbackInfoReturnable<KeyMapping> cir) {
        antimojangplus$recordKeybind(keyBinding);
    }*/
    //?} else {
    @SuppressWarnings("UnresolvedMixinReference")
    @Inject(method = "registerKeyBinding", at = @At("RETURN"))
    private static void antimojangplus$onKeybindRegister(KeyMapping keyBinding, CallbackInfoReturnable<KeyMapping> cir) {
        antimojangplus$recordKeybind(keyBinding);
    }
    //?}

    @Unique
    private static void antimojangplus$recordKeybind(KeyMapping keyBinding) {
        if (keyBinding == null) return;
        
        // Determine which mod is registering this keybind via stack trace
        String modId = ModIdResolver.getModIdFromStacktrace();
        
        if (modId != null) {
            ModRegistry.recordKeybind(modId, keyBinding.getName());
            
            if (!antimojangplus$loggedOnce) {
                antimojangplus$loggedOnce = true;
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Mod keybind tracking active");
            }
        } else {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Could not determine mod for keybind: {}", keyBinding.getName());
        }
    }
}

