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

    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }
}
