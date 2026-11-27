package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

import com.taczammobox.util.AmmoBoxHelper;
import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks the server to move loose ammo from its inventory/Curios/open container into boxes. */
public record SortPacket()  implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SortPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "sort"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SortPacket> STREAM_CODEC = StreamCodec.unit(new SortPacket());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SortPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                packet.handle(serverPlayer);
            }
        });
    }

    private static final int COOLDOWN_TICKS = 5;
    private static final Map<UUID, Long> LAST_SORT = new HashMap<>();

    
    
    public void handle(ServerPlayer player) {
        if (player == null) {
            return;
        }
        long now = player.level().getGameTime();
        Long last = LAST_SORT.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }
        LAST_SORT.put(player.getUUID(), now);
        int packed = AmmoBoxHelper.packLooseAmmo(player.level(), player);
        TaczAmmoBoxMod.LOGGER.debug("Pack key by {}: {} boxes", player.getGameProfile().getName(), packed);
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
    }

    public static void clear(UUID playerId) {
        LAST_SORT.remove(playerId);
    }
}
