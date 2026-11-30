package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.tacz.guns.api.item.IAmmo;
import com.taczammobox.item.PackagedAmmo;
import com.taczammobox.util.AmmoBoxHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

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

    public void handle(ServerPlayer player) {
        if (player == null) {
            return;
        }
        long startedAt = System.currentTimeMillis();
        com.taczammobox.TaczAmmoBoxMod.LOGGER.info("[fill] server got slot={} hand={} at {}", slot,
                player.getMainHandItem().getItem(), startedAt);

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
        com.taczammobox.TaczAmmoBoxMod.LOGGER.info("[fill] server done in {} ms (hand now {})",
                System.currentTimeMillis() - startedAt, player.getMainHandItem().getCount());
    }

    private void handleHeld(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof PackagedAmmo pkg) {
            AmmoBoxHelper.fillAmmoBox(player.level(), player, stack, pkg.getType(), pkg.boxesPerItem());
        } else if (stack.getItem() instanceof IAmmo) {
            AmmoBoxHelper.fillFromLooseAmmo(player.level(), player, stack);
        } else if (stack.getItem() instanceof com.tacz.guns.api.item.IAmmoBox) {
            // Holding the box itself: pull a package (or loose ammo) out of the inventory
            // and feed it. The default box priority already prefers the main hand, so the
            // fill lands in the box the player is looking at.
            fillHeldBox(player);
        }
    }

    /** Feeds the box held in the main hand from the first usable source in the inventory. */
    private void fillHeldBox(ServerPlayer player) {
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (candidate.getItem() instanceof PackagedAmmo pkg) {
                AmmoBoxHelper.fillAmmoBox(player.level(), player, candidate, pkg.getType(), pkg.boxesPerItem());
                return;
            }
        }
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (candidate.getItem() instanceof IAmmo) {
                AmmoBoxHelper.fillFromLooseAmmo(player.level(), player, candidate);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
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
}
