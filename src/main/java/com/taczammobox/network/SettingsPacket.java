package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.WasteSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-authoritative copy of the packing settings.
 *
 * <p>The 1.20.1 packet also carried the feature flags and the autofire tiers; those two
 * classes are still parked, so this version only syncs the waste/packer/loader values.</p>
 */
public record SettingsPacket(boolean waste, int packerTicks, int loaderTicks) implements CustomPacketPayload {

    public static final Type<SettingsPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SettingsPacket::waste,
                    ByteBufCodecs.VAR_INT, SettingsPacket::packerTicks,
                    ByteBufCodecs.VAR_INT, SettingsPacket::loaderTicks,
                    SettingsPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SettingsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> WasteSettings.applyFromServer(
                packet.waste(), packet.packerTicks(), packet.loaderTicks()));
    }
}
