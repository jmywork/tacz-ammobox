package com.taczammobox.util;

import com.tacz.guns.api.item.IGun;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.FeatureFlags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Keeps a round chambered in guns running one of our auto-fire magazines.
 *
 * <p>TACZ chambers the next round inside the bolt script. We cancel that script for tier
 * magazines, so after the first shot the server-side gun had an empty chamber: every later
 * shot was answered with {@code NEED_BOLT} and no bullet was ever spawned, which showed up
 * as "fully automatic but no damage". This mirrors what the sentry does after a shot:
 * push a round into the barrel whenever the magazine still has ammo.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class TierMagazineHelper {

    private TierMagazineHelper() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.isSpectator()) {
            return;
        }
        ItemStack gunStack = player.getMainHandItem();
        if (gunStack.isEmpty() || !FeatureFlags.isTierMagazine(gunStack)) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(gunStack);
        if (gun == null) {
            return;
        }
        AutoFireTier tier = AutoFireTier.of(gunStack);
        if (tier != null && tier.isInfinite()) {
            // The easter magazine never spends its rounds: 1.20.1 topped the stack back up
            // every tick, so do the same here instead of letting TACZ run it dry.
            var index = com.tacz.guns.api.TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack)).orElse(null);
            if (index != null) {
                int magazine = AutoFireTier.refillCapacity(tier, gunStack, index.getGunData());
                if (magazine > 0 && gun.getCurrentAmmoCount(gunStack) < magazine) {
                    gun.setCurrentAmmoCount(gunStack, magazine);
                }
            }
        }
        int ammo = gun.getCurrentAmmoCount(gunStack);
        if (ammo > 0 && !gun.hasBulletInBarrel(gunStack)) {
            gun.setBulletInBarrel(gunStack, true);
        }
    }
}
