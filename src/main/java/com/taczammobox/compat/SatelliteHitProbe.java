package com.taczammobox.compat;

import com.taczammobox.TaczAmmoBoxMod;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Temporary probe: tells us whether a satellite bullet ever lands a hit at all.
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class SatelliteHitProbe {
    private static int logged;

    private SatelliteHitProbe() {
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof EntityKineticBullet bullet && logged < 20) {
            logged++;
            LivingEntity victim = event.getEntity();
            TaczAmmoBoxMod.LOGGER.debug("sat hit: victim={} gun={} dmg={} attacker={}",
                    victim.getType().builtInRegistryHolder().key().location(),
                    bullet.getGunId(),
                    event.getAmount(),
                    event.getSource().getEntity() == null ? "null"
                            : event.getSource().getEntity().getClass().getSimpleName());
        }
    }
}
