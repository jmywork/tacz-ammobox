package com.taczammobox.mixin;

import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.item.ModernKineticGunItem;
import com.taczammobox.config.FeatureFlags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips TACZ's bolt script for tier magazines, but only for real players.
 *
 * <p>The player path removes the bolt gate that capped the fire rate into bursts. Other
 * shooters must keep the vanilla bolt behaviour: the sentry_neutral arm fires through a
 * {@link FakePlayer} and waits for the bolt to finish after every manual-action shot, so
 * cancelling it there leaves the sentry_neutral stuck in its "bolting" state after one shot.</p>
 */
@Mixin(ModernKineticGunItem.class)
public abstract class ModernKineticGunBoltMixin {
    @Unique
    private static boolean taczammobox$warned;
    @Unique
    private static boolean taczammobox$logged;

    @Inject(method = "startBolt", at = @At("HEAD"), cancellable = true, remap = false)
    private void taczammobox$skipBoltScript(ShooterDataHolder holder, ItemStack gunStack, LivingEntity shooter,
            CallbackInfoReturnable<Boolean> cir) {
        try {
            if (!FeatureFlags.autoFire() || !FeatureFlags.isTierMagazine(gunStack)
                    || shooter instanceof FakePlayer) {
                return;
            }
            holder.isBolting = false;
            holder.boltTimestamp = 0;
            // 1.21 also mirrors the flag into synced data; the shot gate reads that copy.
            FeatureFlags.clearBolting(shooter);
            cir.setReturnValue(false);
            if (!taczammobox$logged) {
                taczammobox$logged = true;
                com.taczammobox.TaczAmmoBoxMod.LOGGER.info(
                        "[autofire] bolt script skipped for a tier magazine on {}", shooter.getName().getString());
            }
        } catch (Throwable throwable) {
            if (!taczammobox$warned) {
                taczammobox$warned = true;
                com.taczammobox.TaczAmmoBoxMod.LOGGER.warn("[taczammobox] hook failed once; that override is now inert", throwable);
            }
        }
    }
}
