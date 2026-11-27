package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;

/**
 * Ammo packaging helpers.
 *
 * <p>Only the pieces the sentry and the packer need are ported so far. The 1.20.1 file also
 * filled boxes from loose rounds across Curios and Sophisticated Backpacks; that part comes
 * back with the container compat layer.</p>
 */
public final class AmmoBoxHelper {
    public static final int BOXES_PER_CRATE = 9;
    private static final int FALLBACK_ROUNDS = 60;

    private AmmoBoxHelper() {
    }

    /** Rounds a TACZ ammo box of the given tier can hold. */
    public static int capacity(com.tacz.guns.api.item.IAmmoBox box, net.minecraft.world.item.ItemStack stack,
                               AmmoType type) {
        int level = Math.max(0, box.getAmmoLevel(stack));
        Integer override = com.taczammobox.config.WasteSettings.boxCapacity(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                level, type.ammoId());
        if (override != null) {
            return override;
        }
        return roundsPerBox(type) * 3 * (level + 1);
    }

    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }
}
