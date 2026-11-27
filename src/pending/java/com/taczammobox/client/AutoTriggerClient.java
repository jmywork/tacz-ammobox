package com.taczammobox.client;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.util.AutoFireTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Client half of the tier magazines.
 *
 * <p>TACZ keeps its own fire loop so muzzle flash, recoil and gunshot sound stay intact.
 * The bolt gate lives in the client too: while the local bolt flag is set the client
 * holds shots back and then releases them as a burst, so it is cleared here every tick.
 * The hand animation is suppressed separately in {@code AnimationStateMachineMixin}.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT)
public final class AutoTriggerClient {
    private AutoTriggerClient() {
    }

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack gunStack = player.getMainHandItem();
        IGun gun = IGun.getIGunOrNull(gunStack);
        AutoFireTier tier = AutoFireTier.of(gunStack);
        if (gun == null || tier == null) {
            return;
        }
        CommonGunIndex index = TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack)).orElse(null);
        if (index == null || index.getGunData().getBolt() != Bolt.MANUAL_ACTION) {
            return;
        }
        if (gun.getFireMode(gunStack) != FireMode.AUTO) {
            gun.setFireMode(gunStack, FireMode.AUTO);
        }
        // The server keeps the chamber loaded because the bolt script never runs. The
        // client's own copy of that flag is what TACZ's shoot gate reads, though, and it
        // is only refreshed by item sync, so mirror the server here or every other shot
        // is refused as NEED_BOLT (half the rated fire rate).
        int ammoCount = gun.getCurrentAmmoCount(gunStack);
        int magazine = AutoFireTier.refillCapacity(tier, gunStack, index.getGunData());
        if (magazine > 0 && ammoCount < magazine) {
            // Mirror the server refill locally so the HUD and the client fire gate never
            // see an empty magazine and start a reload.
            gun.setCurrentAmmoCount(gunStack, magazine);
            ammoCount = magazine;
        }
        boolean chambered = gun.hasBulletInBarrel(gunStack);
        if (ammoCount > 0 && !chambered) {
            gun.setBulletInBarrel(gunStack, true);
        } else if (ammoCount <= 0 && chambered) {
            gun.setBulletInBarrel(gunStack, false);
        }
        IClientPlayerGunOperator operator = IClientPlayerGunOperator.fromLocalPlayer(player);
        if (operator != null && operator.getDataHolder() != null) {
            operator.getDataHolder().isBolting = false;
        }
    }
}
