package com.taczammobox.util;

import net.minecraft.world.item.ItemStack;

/**
 * Auto-fire tier table.
 *
 * <p>The 1.20.1 class also rewrote TACZ gun data for the easter-egg magazines. Until that
 * port lands this reports "no tier", which keeps the belt on the gun's stock cadence.</p>
 */
public final class AutoFireTier {
    public static final int TIER_COUNT = 3;

    private AutoFireTier() {
    }

    public static AutoFireTier of(ItemStack gun) {
        return null;
    }

    public boolean isInfinite() {
        return false;
    }

    public int capacity() {
        return 0;
    }
}
