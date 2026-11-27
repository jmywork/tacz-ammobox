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

    /** One box item per ammo type declared in {@link AmmoTypes}. */
    public static final java.util.Map<net.minecraft.resources.ResourceLocation,
            net.neoforged.neoforge.registries.DeferredItem<?>> AMMO_BOXES = new java.util.LinkedHashMap<>();

    static {
        for (com.taczammobox.AmmoType type : AmmoTypes.all()) {
            String name = type.itemName() + "_box";
            AMMO_BOXES.put(type.ammoId(), ITEMS.register(name,
                    () -> new com.taczammobox.item.AmmoBoxItem(type, new net.minecraft.world.item.Item.Properties())));
        }
    }

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
