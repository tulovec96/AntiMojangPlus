package com.antimojangplus.mixin.client;

import com.antimojangplus.AntiMojangPlus;
import com.antimojangplus.core.config.SecurityConfig;
import com.antimojangplus.core.config.SecuritySettings;
import com.antimojangplus.permissions.ModRegistry;
import com.antimojangplus.utilities.LocalAddressUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
//? if >=1.20.5 {
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
//?}
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
//? if >=1.20.2 {
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
//? if >=26.4 {
/*import net.minecraft.network.protocol.common.custom.ModListPayload;
import net.minecraft.network.protocol.common.custom.PropertyMap;
*/
//?}
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;
*/
//?} else {
import net.minecraft.resources.ResourceLocation;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.antimojangplus.core.config.SecurityConstants.Channels.*;

/**
 * Intercepts and filters outgoing custom payloads for brand spoofing and channel filtering.
 * Also tracks server address for LAN detection.
 */
@Mixin(Connection.class)
public class ClientConnectionMixin {
    
    @Shadow
    private Channel channel;
    
    @Inject(method = "channelActive", at = @At("HEAD"))
    private void antimojangplus$onChannelActive(ChannelHandlerContext context, CallbackInfo ci) {
        try {
            if (context.channel() != null && context.channel().remoteAddress() != null) {
                java.net.SocketAddress addr = context.channel().remoteAddress();
                if (addr instanceof java.net.InetSocketAddress inetSocketAddress) {
                    LocalAddressUtil.serverAddress = inetSocketAddress.getAddress().getHostAddress();
                    AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Connected to server: {}", LocalAddressUtil.serverAddress);
                } else {
                    LocalAddressUtil.serverAddress = null;
                }
            }
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Failed to track server address on connect: {}", e.getMessage());
            LocalAddressUtil.serverAddress = null;
        }
    }
    
    @Inject(method = "channelInactive", at = @At("HEAD"))
    private void antimojangplus$onChannelInactive(ChannelHandlerContext context, CallbackInfo ci) {
        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Disconnected from server");
        LocalAddressUtil.serverAddress = null;
    }
    
    @Unique
    private static final AtomicBoolean antimojangplus$logged = new AtomicBoolean(false);
    
    @Unique
    private volatile boolean antimojangplus$pipelineHandlerInstalled = false;
    
    @Unique
    private static final ThreadLocal<Boolean> antimojangplus$sending = ThreadLocal.withInitial(() -> false);
    
    @Unique
    private void antimojangplus$ensurePipelineHandler() {
        //? if >=1.20.2 {
        if (antimojangplus$pipelineHandlerInstalled || channel == null) {
            return;
        }

        try {
            ChannelPipeline pipeline = channel.pipeline();
            if (pipeline.get("antimojangplus_filter") == null) {
                pipeline.addAfter("encoder", "antimojangplus_filter", new OpsecPacketFilter());
                antimojangplus$pipelineHandlerInstalled = true;
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Installed Netty pipeline filter (after encoder)");
            }
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.error("[AntiMojangPlus] Failed to install pipeline handler: {}", e.getMessage(), e);
        }
        //?}
    }

    //? if >=1.20.2 {
    @Unique
    private static class OpsecPacketFilter extends ChannelOutboundHandlerAdapter {
        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
            if (!(msg instanceof Packet<?> packet)) {
                ctx.write(msg, promise);
                return;
            }
            
            if (!(packet instanceof ServerboundCustomPayloadPacket customPayloadPacket)) {
                ctx.write(msg, promise);
                return;
            }
            
            CustomPacketPayload payload = customPayloadPacket.payload();
            //? if >=1.21.11 {
            /*Identifier payloadId = payload.type().id();*/
            //?} else if >=1.20.5 {
            ResourceLocation payloadId = payload.type().id();
            //?} else {
            /*ResourceLocation payloadId = payload.id();
            *///?}

            // ALWAYS track channels from minecraft:register packets for whitelist support
            // This runs regardless of spoofing settings so /antimojangplus channels is accurate
            //? if >=1.20.5 {
            if (payload instanceof RegistrationPayload registrationPayload) {
                String namespace = payloadId.getNamespace();
                String path = payloadId.getPath();
                if (MINECRAFT.equals(namespace) && REGISTER.equals(path)) {
                    antimojangplus$trackChannelsFromPayload(registrationPayload.channels());
                }
            }
            //?}

            SecurityConfig config = SecurityConfig.getInstance();
            if (!config.shouldSpoofChannels()) {
                ctx.write(msg, promise);
                return;
            }

            if (payload instanceof BrandPayload) {
                ctx.write(msg, promise);
                return;
            }

            //? if >=26.4 {
            /*if (payload instanceof ModListPayload modListPayload) {
                ModListPayload replacement = antimojangplus$filterModListPayload(modListPayload, config);
                if (replacement != null) {
                    ctx.write(new ServerboundCustomPayloadPacket(replacement), promise);
                } else {
                    ctx.write(msg, promise);
                }
                return;
            }*/
            //?}

            if (config.getSettings().isVanillaMode()) {
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] VANILLA MODE (pipeline) - Blocking: {}", payloadId);
                promise.setSuccess();
                return;
            }

            if (config.getSettings().isFabricMode()) {
                String namespace = payloadId.getNamespace();
                String path = payloadId.getPath();

                if (MINECRAFT.equals(namespace) && (REGISTER.equals(path) || UNREGISTER.equals(path))) {
                    //? if >=1.20.5 {
                    if (payload instanceof RegistrationPayload registrationPayload) {
                        // Use ModRegistry.isWhitelistedChannel which handles:
                        // - minecraft:* channels
                        // - Whitelisted mod channels (including fabric API modules via DEFAULT_FABRIC_MODS)
                        //? if >=1.21.11 {
                        /*List<Identifier> filtered = registrationPayload.channels().stream()*/
                        //?} else {
                        List<ResourceLocation> filtered = registrationPayload.channels().stream()
                        //?}
                            .filter(ModRegistry::isWhitelistedChannel)
                            .toList();
                        
                        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE (pipeline) - Filtered channels: {} -> {}", 
                            registrationPayload.channels().size(), filtered.size());
                        
                        if (filtered.isEmpty()) {
                            promise.setSuccess();
                            return;
                        }
                        
                        RegistrationPayload newPayload = antimojangplus$createRegistrationPayload(registrationPayload, new ArrayList<>(filtered));
                        if (newPayload != null) {
                            ctx.write(new ServerboundCustomPayloadPacket(newPayload), promise);
                            return;
                        }
                    }
                    //?}
                    promise.setSuccess();
                    return;
                }

                // Everything else gates on isWhitelistedChannel, incl. minecraft: masquerading mods
                // (e.g. fancymenu_packet_bridge) — never short-circuit minecraft: to allow.
                if (ModRegistry.isWhitelistedChannel(payloadId)) {
                    ctx.write(msg, promise);
                    return;
                }

                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE (pipeline) - Blocking mod channel: {}", payloadId);
                promise.setSuccess();
                return;
            }
            
            ctx.write(msg, promise);
        }
    }


    @Inject(method = "configurePacketHandler", at = @At("TAIL"))
    private void onConfigurePacketHandler(CallbackInfo ci) {
        antimojangplus$ensurePipelineHandler();
    }
    //?}
    
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void onSend(Packet<?> packet, CallbackInfo ci) {
        antimojangplus$ensurePipelineHandler();
        
        if (antimojangplus$logged.compareAndSet(false, true)) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Connection.send mixin active!");
        }
        handleOutgoingPacket(packet, ci, (Connection)(Object)this);
    }
    
    
    @Unique
    private void handleOutgoingPacket(Packet<?> packet, CallbackInfo ci, Connection connection) {
        //? if <1.20.2 {
        /*if (antimojangplus$sending.get()) {
            return;
        }

        // 1.20.1 lives in net.minecraft.network.protocol.game, not .common,
        // and wraps a raw FriendlyByteBuf instead of a typed CustomPacketPayload.
        if (!(packet instanceof net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket customPayloadPacket)) {
            return;
        }

        ResourceLocation channelId = customPayloadPacket.getIdentifier();
        String namespace = channelId.getNamespace();
        String path = channelId.getPath();

        // Always track channels from minecraft:register packets so /antimojangplus channels
        // and whitelist UI know what the server would otherwise see.
        if (MINECRAFT.equals(namespace) && REGISTER.equals(path)) {
            antimojangplus$trackChannelsFromPayload(antimojangplus$readRegisterPayload(customPayloadPacket.getData()));
        }

        SecurityConfig config = SecurityConfig.getInstance();
        if (!config.shouldSpoofChannels()) {
            return;
        }

        // Brand: let through — ClientBrandRetrieverMixin already spoofs the string.
        if (MINECRAFT.equals(namespace) && "brand".equals(path)) {
            return;
        }

        if (config.getSettings().isVanillaMode()) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] VANILLA MODE - Blocking: {}", channelId);
            ci.cancel();
            return;
        }

        if (config.getSettings().isFabricMode()) {
            if (MINECRAFT.equals(namespace) && (REGISTER.equals(path) || UNREGISTER.equals(path))) {
                java.util.List<ResourceLocation> originalChannels =
                    antimojangplus$readRegisterPayload(customPayloadPacket.getData());
                java.util.List<ResourceLocation> filteredChannels = originalChannels.stream()
                    .filter(ModRegistry::isWhitelistedChannel)
                    .toList();

                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Filtered channels: {} -> {}",
                    originalChannels.size(), filteredChannels.size());

                ci.cancel();

                if (filteredChannels.isEmpty()) {
                    return;
                }

                net.minecraft.network.FriendlyByteBuf newData = antimojangplus$writeRegisterPayload(filteredChannels);
                antimojangplus$sending.set(true);
                try {
                    connection.send(new net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket(channelId, newData));
                } finally {
                    antimojangplus$sending.set(false);
                }
                return;
            }

            if (MINECRAFT.equals(namespace) && MCO.equals(path)) {
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Blocking minecraft:mco to match stock Fabric");
                ci.cancel();
                return;
            }

            // minecraft: masquerading mods gate on isWhitelistedChannel too — no short-circuit.
            if (ModRegistry.isWhitelistedChannel(channelId)) {
                return;
            }

            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Blocking mod channel: {}", channelId);
            ci.cancel();
        }
        return;
        *///?}
        //? if >=1.20.2 {
        if (antimojangplus$sending.get()) {
            return;
        }

        // Keybind protection is handled globally by KeybindContentsMixin
        // This handler only processes brand/channel spoofing

        if (!(packet instanceof ServerboundCustomPayloadPacket customPayloadPacket)) {
            return;
        }

        CustomPacketPayload payload = customPayloadPacket.payload();
        //? if >=1.21.11 {
        /*Identifier payloadId = payload.type().id();*/
        //?} else if >=1.20.5 {
        ResourceLocation payloadId = payload.type().id();
        //?} else {
        /*ResourceLocation payloadId = payload.id();
        *///?}

        // ALWAYS track channels from minecraft:register packets for whitelist support
        // This runs regardless of spoofing settings so /antimojangplus channels is accurate
        //? if >=1.20.5 {
        if (payload instanceof RegistrationPayload registrationPayload) {
            String namespace = payloadId.getNamespace();
            String path = payloadId.getPath();
            if (MINECRAFT.equals(namespace) && REGISTER.equals(path)) {
                antimojangplus$trackChannelsFromPayload(registrationPayload.channels());
            }
        }
        //?}

        SecurityConfig config = SecurityConfig.getInstance();
        if (!config.shouldSpoofChannels()) {
            return;
        }

        if (payload instanceof BrandPayload) {
            return;
        }

        //? if >=26.4 {
        /*if (payload instanceof ModListPayload modListPayload) {
            ModListPayload replacement = antimojangplus$filterModListPayload(modListPayload, config);
            if (replacement != null) {
                ci.cancel();
                antimojangplus$sending.set(true);
                try {
                    connection.send(new ServerboundCustomPayloadPacket(replacement));
                } finally {
                    antimojangplus$sending.set(false);
                }
            }
            return;
        }*/
        //?}
        
        if (config.getSettings().isVanillaMode()) {
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] VANILLA MODE - Blocking: {}", payloadId);
            ci.cancel();
            return;
        }
        
        if (config.getSettings().isFabricMode()) {
            String namespace = payloadId.getNamespace();
            String path = payloadId.getPath();
            
            if (MINECRAFT.equals(namespace) && (REGISTER.equals(path) || UNREGISTER.equals(path))) {
                //? if >=1.20.5 {
                if (payload instanceof RegistrationPayload registrationPayload) {
                    antimojangplus$handleMinecraftRegisterForFabric(registrationPayload, ci, connection);
                } else {
                    AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Blocking unknown {}: {}",
                        payloadId, payload.getClass().getName());
                    ci.cancel();
                }
                //?} else {
                /*// 1.20.4 and below: fabric-networking-api lacks RegistrationPayload — block
                // any minecraft:register/unregister payload outright in fabric mode (matches
                // the post-1.20.5 fabric-blocks-non-whitelisted-channels intent).
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Blocking {} payload (pre-1.20.5 path): {}",
                    path, payload.getClass().getName());
                ci.cancel();
                *///?}
                return;
            }

            if (MINECRAFT.equals(namespace) && MCO.equals(path)) {
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Blocking minecraft:mco to match stock Fabric");
                ci.cancel();
                return;
            }
            
            // Everything else gates on isWhitelistedChannel, incl. minecraft: masquerading mods
            // (e.g. fancymenu_packet_bridge) — never short-circuit minecraft: to allow.
            if (ModRegistry.isWhitelistedChannel(payloadId)) {
                return;
            }

            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Blocking mod channel: {}", payloadId);
            ci.cancel();
            return;
        }
        //?}
    }


    //? if >=26.4 {
    /*@Unique
    private static ModListPayload antimojangplus$filterModListPayload(ModListPayload modListPayload, SecurityConfig config) {
        SecuritySettings settings = config.getSettings();
        if (settings.isVanillaMode()) {
            if (modListPayload.entries().isEmpty()) {
                return null;
            }
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] VANILLA MODE - Stripping minecraft:mod_list ({} entries -> 0)",
                modListPayload.entries().size());
            return ModListPayload.createClient();
        }
        if (settings.isFabricMode()) {
            if (!settings.isWhitelistEnabled()) {
                if (modListPayload.entries().isEmpty()) {
                    return null;
                }
                AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Stripping minecraft:mod_list (whitelist OFF)");
                return ModListPayload.createClient();
            }
            Map<Identifier, PropertyMap> filtered = new LinkedHashMap<>();
            for (Map.Entry<Identifier, PropertyMap> entry : modListPayload.entries().entrySet()) {
                Identifier entryId = entry.getKey();
                if ("minecraft".equals(entryId.getNamespace())) {
                    filtered.put(entryId, entry.getValue());
                    continue;
                }
                String owner = ModRegistry.resolveOwningModForNamespace(entryId.getNamespace());
                if (owner != null && ModRegistry.isModWhitelisted(owner)) {
                    filtered.put(entryId, entry.getValue());
                }
            }
            if (filtered.size() == modListPayload.entries().size()) {
                return null;
            }
            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Filtered minecraft:mod_list: {} -> {}",
                modListPayload.entries().size(), filtered.size());
            return new ModListPayload(Map.copyOf(filtered));
        }
        return null;
    }*/
    //?}

    //? if >=1.20.5 {
    @Unique
    private void antimojangplus$handleMinecraftRegisterForFabric(RegistrationPayload original, CallbackInfo ci, Connection connection) {
        //? if >=1.21.11 {
        /*List<Identifier> originalChannels = original.channels();*/
        //?} else {
        List<ResourceLocation> originalChannels = original.channels();
        //?}
        
        // Track ALL channels before filtering - this is what the server would see
        antimojangplus$trackAllChannels(originalChannels);
        
        // Use ModRegistry.isWhitelistedChannel which handles:
        // - minecraft:* channels
        // - Whitelisted mod channels (including fabric API modules via DEFAULT_FABRIC_MODS)
        //? if >=1.21.11 {
        /*List<Identifier> filteredChannels = originalChannels.stream()*/
        //?} else {
        List<ResourceLocation> filteredChannels = originalChannels.stream()
        //?}
            .filter(ModRegistry::isWhitelistedChannel)
            .toList();
        
        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] FABRIC MODE - Filtered channels: {} -> {}", 
            originalChannels.size(), filteredChannels.size());
        
        ci.cancel();
        
        if (filteredChannels.isEmpty()) {
            return;
        }
        
        RegistrationPayload filteredPayload = antimojangplus$createRegistrationPayload(original, new ArrayList<>(filteredChannels));
        if (filteredPayload == null) {
            AntiMojangPlus.LOGGER.error("[AntiMojangPlus] Could not create filtered RegistrationPayload");
            return;
        }
        
        antimojangplus$sending.set(true);
        try {
            connection.send(new ServerboundCustomPayloadPacket(filteredPayload));
        } finally {
            antimojangplus$sending.set(false);
        }
    }
    //?}

    /**
     * Track ALL channels from the minecraft:register packet.
     * This is the authoritative source - exactly what the server would see.
     */
    @Unique
    //? if >=1.21.11 {
    /*private void antimojangplus$trackAllChannels(List<Identifier> channels) {*/
    //?} else {
    private void antimojangplus$trackAllChannels(List<ResourceLocation> channels) {
    //?}
        antimojangplus$trackChannelsFromPayload(channels);
    }

    //? if <1.20.2 {
    /*// Parse a 1.20.1 minecraft:register/unregister payload — null-byte-separated
    // raw UTF-8 channel IDs. Read non-destructively so the source packet still
    // serializes correctly if we let it through.
    @Unique
    private static List<ResourceLocation> antimojangplus$readRegisterPayload(net.minecraft.network.FriendlyByteBuf data) {
        int readable = data.readableBytes();
        if (readable <= 0) return java.util.Collections.emptyList();
        byte[] bytes = new byte[readable];
        data.getBytes(data.readerIndex(), bytes);
        String joined = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        List<ResourceLocation> result = new ArrayList<>();
        for (String token : joined.split(" ")) {
            if (token.isEmpty()) continue;
            ResourceLocation parsed = ResourceLocation.tryParse(token);
            if (parsed != null) result.add(parsed);
        }
        return result;
    }

    @Unique
    private static net.minecraft.network.FriendlyByteBuf antimojangplus$writeRegisterPayload(List<ResourceLocation> channels) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < channels.size(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(channels.get(i).toString());
        }
        byte[] bytes = sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        net.minecraft.network.FriendlyByteBuf buf =
            new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer(bytes.length));
        buf.writeBytes(bytes);
        return buf;
    }
    *///?}
    
    /**
     * Static method to track channels - can be called from both instance and static contexts.
     */
    @Unique
    //? if >=1.21.11 {
    /*private static void antimojangplus$trackChannelsFromPayload(List<Identifier> channels) {*/
    //?} else {
    private static void antimojangplus$trackChannelsFromPayload(List<ResourceLocation> channels) {
    //?}
        if (channels == null || channels.isEmpty()) return;
        AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Tracking {} channels from minecraft:register packet", channels.size());
        //? if >=1.21.11 {
        /*for (Identifier channel : channels) {*/
        //?} else {
        for (ResourceLocation channel : channels) {
        //?}
            String namespace = channel.getNamespace();

            // Forge "common" alias is never a fingerprint.
            if ("c".equals(namespace)) {
                continue;
            }

            // Attribute mods masquerading under minecraft: (e.g. fancymenu_packet_bridge) by path.
            if ("minecraft".equals(namespace)) {
                String owner = ModRegistry.resolveOwningModForChannel(namespace, channel.getPath());
                if (owner != null) {
                    ModRegistry.recordChannel(owner, channel);
                }
                continue;
            }

            // Resolve namespace to actual mod ID(s).
            // NOTE: Do NOT use ModIdResolver.getModIdFromStacktrace() here -- this runs during
            // packet processing, not mod registration, so the stack trace would show Netty/MC/AntiMojangPlus
            // frames, not the registering mod's frames.
            Set<String> resolvedModIds = ModRegistry.resolveModIdsForNamespace(namespace);
            if (!resolvedModIds.isEmpty()) {
                for (String modId : resolvedModIds) {
                    ModRegistry.recordChannel(modId, channel);
                }
            } else {
                // Fall back to namespace as mod ID (backwards compat)
                ModRegistry.recordChannel(namespace, channel);
            }
        }
    }
    
    //? if >=1.20.5 {
    @Unique
    //? if >=1.21.11 {
    /*private static RegistrationPayload antimojangplus$createRegistrationPayload(RegistrationPayload original, List<Identifier> channels) {*/
    //?} else {
    private static RegistrationPayload antimojangplus$createRegistrationPayload(RegistrationPayload original, List<ResourceLocation> channels) {
    //?}
        try {
            for (Constructor<?> constructor : RegistrationPayload.class.getDeclaredConstructors()) {
                if (constructor.getParameterCount() == 2) {
                    constructor.setAccessible(true);
                    try {
                        //? if >=26.1 {
                        /*return (RegistrationPayload) constructor.newInstance(original.type(), channels);*/
                        //?} else {
                        return (RegistrationPayload) constructor.newInstance(original.id(), channels);
                        //?}
                    } catch (Exception e1) {
                        try {
                            //? if >=26.1 {
                            /*return (RegistrationPayload) constructor.newInstance(channels, original.type());*/
                            //?} else {
                            return (RegistrationPayload) constructor.newInstance(channels, original.id());
                            //?}
                        } catch (Exception e2) {
                            AntiMojangPlus.LOGGER.debug("[AntiMojangPlus] Failed parameter order attempt: {}", e2.getMessage());
                        }
                    }
                }
            }
        } catch (Exception e) {
            AntiMojangPlus.LOGGER.error("[AntiMojangPlus] Failed to create RegistrationPayload: {}", e.getMessage(), e);
        }
        AntiMojangPlus.LOGGER.warn("[AntiMojangPlus] Unable to create RegistrationPayload - no compatible constructor found");
        return null;
    }
    //?}
}
