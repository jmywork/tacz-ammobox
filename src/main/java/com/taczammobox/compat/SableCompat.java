package com.taczammobox.compat;

import net.neoforged.fml.ModList;

/**
 * Soft switch for Sable (the physics engine behind Create: Aeronautics).
 *
 * <p>No Sable classes are referenced from here: the JVM only loads
 * {@link SableServer} / {@link SableClient} when {@link #present()} is true, so the mod
 * still works on installs without Sable.</p>
 */
public final class SableCompat {
    private static final boolean PRESENT = ModList.get().isLoaded("sable");

    private SableCompat() {
    }

    public static boolean present() {
        return PRESENT;
    }
}
