package com.taczammobox.client;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.item.PackagedAmmo;
import com.taczammobox.network.ModNetwork;
import com.tacz.guns.api.item.IAmmo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT)
public final class ClientInput {
    private ClientInput() {
    }

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            return;
        }
        if (ModKeyMappings.FOCUS_TARGET.consumeClick()) {
            ModNetwork.sendFocus(pickFocusTarget(minecraft));
        }
        if (ModKeyMappings.SORT_AMMO.consumeClick()) {
            TaczAmmoBoxMod.LOGGER.debug("[key] pack pressed");
            ModNetwork.sendPack();
        }
        if (!(minecraft.player.getMainHandItem().getItem() instanceof PackagedAmmo)
                && !(minecraft.player.getMainHandItem().getItem() instanceof IAmmo)
                && !(minecraft.player.getMainHandItem().getItem() instanceof com.tacz.guns.api.item.IAmmoBox)) {
            return;
        }
        if (ModKeyMappings.FILL_AMMO_BOX.consumeClick()) {
            TaczAmmoBoxMod.LOGGER.info("[fill] press hand={} at {}",
                    BuiltInRegistries.ITEM.getKey(minecraft.player.getMainHandItem().getItem()),
                    System.currentTimeMillis());
            ModNetwork.sendFill();
        }
    }

    /** Diagnostic: reports when the client copy of an ammo box changes, with a timestamp. */
    private static int taczammobox$lastBoxCount = Integer.MIN_VALUE;

    @SubscribeEvent
    public static void watchAmmoBox(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        int count = -1;
        var inventory = minecraft.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof com.tacz.guns.api.item.IAmmoBox box) {
                count = box.getAmmoCount(stack);
                break;
            }
        }
        if (count != taczammobox$lastBoxCount) {
            TaczAmmoBoxMod.LOGGER.info("[fill] client box count {} -> {} at {}",
                    taczammobox$lastBoxCount, count, System.currentTimeMillis());
            taczammobox$lastBoxCount = count;
        }
    }

    /** What the crosshair is on: vanilla's own pick first, then a manual ray. */
    private static int pickFocusTarget(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return 0;
        }
        if (minecraft.crosshairPickEntity != null) {
            return minecraft.crosshairPickEntity.getId();
        }
        var player = minecraft.player;
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(64.0D));
        AABB box = player.getBoundingBox().expandTowards(look.scale(64.0D)).inflate(1.0D);
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player, eye, end, box,
                entity -> !entity.isSpectator() && entity.isPickable(), 64.0D * 64.0D);
        return hit == null ? 0 : hit.getEntity().getId();
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        if (event.getAction() != 1) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !(minecraft.screen instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        if (screen.getFocused() instanceof EditBox) {
            return;
        }
        if (ModKeyMappings.SORT_AMMO.matches(event.getKey(), event.getScanCode())) {
            ModNetwork.sendPack();
            return;
        }
        if (!ModKeyMappings.FILL_AMMO_BOX.matches(event.getKey(), event.getScanCode())) {
            return;
        }
        Slot hovered = screen.getSlotUnderMouse();
        if (hovered == null) {
            return;
        }
        ItemStack stack = hovered.getItem();
        if (!(stack.getItem() instanceof PackagedAmmo) && !(stack.getItem() instanceof IAmmo)) {
            return;
        }
        ModNetwork.sendFill(hovered.index, screen.getMenu().containerId);
    }
}