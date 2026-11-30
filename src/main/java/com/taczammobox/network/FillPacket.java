package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;

import com.tacz.guns.api.item.IAmmo;
import com.taczammobox.item.PackagedAmmo;
import com.taczammobox.util.AmmoBoxHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code slot < 0} means "use the main hand"; otherwise the client is asking to
 * fill from the hovered slot of its currently open container.
 */
public record FillPacket(int slot, int containerId)  implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<FillPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "fill"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FillPacket> STREAM_CODEC = StreamCodec.composite(
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, FillPacket::slot,
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, FillPacket::containerId,
                    FillPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FillPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                packet.handle(serverPlayer);
            }
        });
    }

    private static final int COOLDOWN_TICKS = 2;
    private static final Map<UUID, Long> LAST_FILL = new HashMap<>();

    
    
    public void handle(ServerPlayer player) {
        if (player == null) {
            return;
        }
        long now = player.level().getGameTime();
        Long last = LAST_FILL.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }
        LAST_FILL.put(player.getUUID(), now);
        com.taczammobox.TaczAmmoBoxMod.LOGGER.debug("[fill] server got slot={} hand={}", slot,
                player.getMainHandItem().getItem());

        if (slot < 0) {
            handleHeld(player);
        } else {
            handleSlot(player);
        }
        // The box (and the consumed package) usually live in the player's own inventory.
        // Writing through the inventory handler does not notify the client in 1.21, and a
        // diff-based broadcast misses in-place stack mutations, so push the whole state.
        if (player.containerMenu != null) {
            player.containerMenu.broadcastFullState();
        }
    }

    private void handleHeld(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof PackagedAmmo pkg) {
            AmmoBoxHelper.fillAmmoBox(player.level(), player, stack, pkg.getType(), pkg.boxesPerItem());
        } else if (stack.getItem() instanceof IAmmo) {
            AmmoBoxHelper.fillFromLooseAmmo(player.level(), player, stack);
        }
    }

    private void handleSlot(ServerPlayer player) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId || slot >= menu.slots.size()) {
            return;
        }
        Slot sourceSlot = menu.getSlot(slot);
        if (sourceSlot instanceof ResultSlot) {
            return;
        }
        ItemStack stack = sourceSlot.getItem();
        if (stack.getItem() instanceof PackagedAmmo pkg) {
            AmmoBoxHelper.fillAmmoBox(player.level(), player, stack, pkg.getType(), pkg.boxesPerItem());
        } else if (stack.getItem() instanceof IAmmo) {
            AmmoBoxHelper.fillFromLooseAmmo(player.level(), player, stack);
        } else {
            return;
        }
        sourceSlot.setChanged();
        menu.broadcastChanges();
    }

    public static void clear(UUID playerId) {
        LAST_FILL.remove(playerId);
    }
}
