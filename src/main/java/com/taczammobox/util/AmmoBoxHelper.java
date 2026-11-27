package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;

/**
 * Ammo packaging helpers.
 *
 * <p>Only the pieces the sentry needs are ported so far: the 1.20.1 file also packed and
 * unpacked boxes through item NBT, which has to be reworked on top of data components
 * before the box items come back.</p>
 */
public final class AmmoBoxHelper {
    public static final int BOXES_PER_CRATE = 9;
    private static final int FALLBACK_ROUNDS = 60;

    private AmmoBoxHelper() {
    }

    /**
     * One box holds exactly one stack of the ammo type, using TACZ's own
     * {@code stack_size} (gun packs are free to change it per ammo).
     */
    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }
}
