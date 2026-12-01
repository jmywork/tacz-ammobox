package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Turntable angles for one sentry.
 *
 * <p>Sending these through the block entity update tag meant the mounted gun's NBT
 * travelled with every angle tick. This payload carries three floats instead, so the
 * update tag is only used for real content changes (the gun, on chunk load).</p>
 */
public record SentryAnglesPacket(BlockPos pos, float gimbal, float pitch, float homeYaw)
        implements CustomPacketPayload {

    public static final Type<SentryAnglesPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "sentry_angles"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SentryAnglesPacket> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC, SentryAnglesPacket::pos,
                    ByteBufCodecs.FLOAT, SentryAnglesPacket::gimbal,
                    ByteBufCodecs.FLOAT, SentryAnglesPacket::pitch,
                    ByteBufCodecs.FLOAT, SentryAnglesPacket::homeYaw,
                    SentryAnglesPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SentryAnglesPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            if (level.getBlockEntity(packet.pos()) instanceof com.taczammobox.block.SentryBlockEntity sentry) {
                sentry.applyRemoteAngles(packet.gimbal(), packet.pitch(), packet.homeYaw());
            }
        });
    }
}
