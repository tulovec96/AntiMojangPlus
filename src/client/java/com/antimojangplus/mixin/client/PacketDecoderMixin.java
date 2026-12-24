package com.antimojangplus.mixin.client;

//? if >=1.20.5 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.antimojangplus.monitoring.PacketContext;
import com.antimojangplus.network.NetworkGuard;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketDecoder;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PacketDecoder.class)
public class PacketDecoderMixin {

    @WrapOperation(
        method = "decode",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/codec/StreamCodec;decode(Ljava/lang/Object;)Ljava/lang/Object;")
    )
    private Object antimojangplus$wrapDecode(StreamCodec instance, Object buffer, Operation<Object> original) {
        PacketContext.setProcessingPacket(true);
        PacketContext.setDecodingPayload(true);
        try {
            if (buffer instanceof FriendlyByteBuf friendly) {
                int readable = friendly.readableBytes();
                if (!NetworkGuard.allowInboundBytes(readable, PacketContext.getPacketName())) {
                    throw new io.netty.handler.codec.DecoderException("Packet exceeds configured size limit");
                }
            }
            return original.call(instance, buffer);
        } finally {
            PacketContext.setDecodingPayload(false);
            PacketContext.setProcessingPacket(false);
        }
    }
}
//?} else {
/*
import net.minecraft.network.protocol.PacketUtils;
import org.spongepowered.asm.mixin.Mixin;

// 1.20.4 and below: StreamCodec doesn't exist (introduced in 1.20.5 with the codec rewrite).
// Empty mixin into a stable class — packet decode flag is set via PacketProcessorMixin /
// PacketUtilsMixin on the message-handle path instead.
@Mixin(PacketUtils.class)
public class PacketDecoderMixin {
}
*///?}
