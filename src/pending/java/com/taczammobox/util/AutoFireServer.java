package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Keeps tier magazines ready to fire and accounts for their ammunition.
 *
 * <p>TACZ fires client-side (that is where the muzzle flash, recoil and gunshot sound are
 * played), so this mod leaves shooting to TACZ and only removes the bolt gate: the bolt
 * flag is cleared on both sides and the bolt script is skipped, which is what used to
 * cap every tier at the same bursty cadence.</p>
 *
 * <p>Because the bolt script no longer runs, the round it would have pulled from the
 * magazine is taken here, on the server's shot event: exactly one round per shot, no
 * free rounds and no double consumption.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class AutoFireServer {
    private AutoFireServer() {
    }

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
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
        // TACZ's client fire loop only keeps shooting while the gun is in AUTO. This has
        // to be set on the server stack too, otherwise the item sync keeps overwriting the
        // client's forced AUTO and the gun fires in stutters.
        if (gun.getFireMode(gunStack) != FireMode.AUTO) {
            gun.setFireMode(gunStack, FireMode.AUTO);
            player.getInventory().setChanged();
            if (player.containerMenu != null) {
                player.containerMenu.broadcastChanges();
            }
        }
        ShooterDataHolder holder = IGunOperator.fromLivingEntity(player).getDataHolder();
        holder.isBolting = false;
        holder.boltTimestamp = 0;
        // Keep the chamber loaded so TACZ's NEED_BOLT check passes; an empty magazine must
        // block shooting though, otherwise the last round would never run out.
        boolean loaded = gun.hasBulletInBarrel(gunStack);
        int count = gun.getCurrentAmmoCount(gunStack);
        int magazine = AutoFireTier.refillCapacity(tier, gunStack, index.getGunData());
        if (magazine > 0 && count < magazine) {
            // Easter magazine: the shot was never really spent, so top the stack back up
            // instead of letting TACZ run into a reload. Only write on a mismatch so an
            // idle trigger does not dirty the item every tick.
            gun.setCurrentAmmoCount(gunStack, magazine);
            count = magazine;
            loaded = true;
        }
        if (count <= 0 && loaded) {
            gun.setBulletInBarrel(gunStack, false);
        } else if (count > 0 && !loaded) {
            gun.setBulletInBarrel(gunStack, true);
        }
    }

    /** Takes the round the skipped bolt script would have chambered. */
    @SubscribeEvent
    public static void onGunShoot(GunShootEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER) {
            return;
        }
        ItemStack gunStack = event.getGunItemStack();
        AutoFireTier tier = AutoFireTier.of(gunStack);
        if (tier == null) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(gunStack);
        if (gun == null) {
            return;
        }
        if (tier.isInfinite()) {
            // No round is spent; keep the chamber flag so the next shot passes NEED_BOLT.
            gun.setBulletInBarrel(gunStack, true);
            return;
        }
        int count = gun.getCurrentAmmoCount(gunStack);
        if (count > 0) {
            gun.setCurrentAmmoCount(gunStack, count - 1);
        }
        gun.setBulletInBarrel(gunStack, true);
    }
}
