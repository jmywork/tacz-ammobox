package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredItem<?> SENTRY_FRIENDLY =
            ITEMS.registerSimpleBlockItem("sentry_friendly", ModBlocks.SENTRY_FRIENDLY);
    public static final DeferredItem<?> SENTRY_NEUTRAL =
            ITEMS.registerSimpleBlockItem("sentry_neutral", ModBlocks.SENTRY_NEUTRAL);
    public static final DeferredItem<?> SENTRY_HOSTILE =
            ITEMS.registerSimpleBlockItem("sentry_hostile", ModBlocks.SENTRY_HOSTILE);

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
