package com.taczammobox.util;

import com.taczammobox.config.EnergySettings;
import com.taczammobox.config.FeatureFlags;

/**
 * Shared FE accounting for the machines and sentries.
 *
 * <p>While {@code [features] energy} is false every gate returns true and the blocks
 * never touch their buffer, so an untouched install behaves exactly like 0.6.0-hotfix.
 * Machines pay per tick of actual processing, sentries pay per shot; both amounts come
 * from {@code taczammobox-common.toml}.</p>
 */
public final class FePower {

    /** Implemented by every block entity that owns an FE buffer. */
    public interface Consumer {
        EnergyBuffer energyBuffer();

        /** Key used in {@code energy.json}: {@code packer} / {@code loader} / ... */
        String energyKey();

        /** True for machines (per-tick cost), false for sentries (per-shot cost). */
        boolean isMachineFe();
    }

    private FePower() {
    }

    /** One tick of machine work; false means "no power, pause". */
    public static boolean machineTick(Consumer consumer) {
        if (!FeatureFlags.energy()) {
            return true;
        }
        return consumer.energyBuffer().consume(EnergySettings.machine(consumer.energyKey()).perTick());
    }

    /** One sentry shot; false means "no power, hold fire". */
    public static boolean sentryShot(Consumer consumer) {
        if (!FeatureFlags.energy()) {
            return true;
        }
        return consumer.energyBuffer().consume(EnergySettings.sentry(consumer.energyKey()).perShot());
    }

    /** Buffer size from the config, used when a block entity is created. */
    public static int capacityFor(String key, boolean machine) {
        EnergySettings.Entry entry = machine ? EnergySettings.machine(key) : EnergySettings.sentry(key);
        return Math.max(0, entry.capacity());
    }
}
