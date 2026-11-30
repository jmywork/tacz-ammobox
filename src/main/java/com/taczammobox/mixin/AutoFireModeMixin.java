package com.taczammobox.mixin;

import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.item.nbt.GunItemDataAccessor;
import com.taczammobox.config.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reports {@link FireMode#AUTO} for guns carrying one of our auto-fire magazines.
 *
 * <p>TACZ 1.21's client gate ({@code ShootKey.autoShoot}) only calls
 * {@code chargeShoot(true)} on a fresh press unless the gun's fire mode is AUTO, so a
 * bolt-action gun stayed single-shot no matter what the bolt/interval hooks did. Reporting
 * AUTO here — derived from the mounted attachment, not from stored state — keeps client and
 * server in agreement without having to sync a component.</p>
 */
@Mixin(GunItemDataAccessor.class)
public interface AutoFireModeMixin {
    @Inject(method = "getFireMode", at = @At("RETURN"), cancellable = true, remap = false)
    private void taczammobox$forceAutoFire(ItemStack stack, CallbackInfoReturnable<FireMode> cir) {
        try {
            if (cir.getReturnValue() == FireMode.AUTO) {
                return;
            }
            if (!FeatureFlags.autoFire() || !FeatureFlags.isTierMagazine(stack)) {
                return;
            }
            cir.setReturnValue(FireMode.AUTO);
        } catch (Throwable ignored) {
            // Leave TACZ's own answer alone when anything about this check fails.
        }
    }
}
