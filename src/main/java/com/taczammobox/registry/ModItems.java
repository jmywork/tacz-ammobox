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
            String name = "box_" + type.itemName();
            AMMO_BOXES.put(type.ammoId(), ITEMS.register(name,
                    () -> new com.taczammobox.item.AmmoBoxItem(type, new net.minecraft.world.item.Item.Properties())));
        }
    }

    /** The box item for an ammo type, or null when that ammo has no packaged form. */
    public static net.minecraft.world.item.Item box(net.minecraft.resources.ResourceLocation ammoId) {
        var holder = AMMO_BOXES.get(ammoId);
        return holder == null ? null : holder.get();
    }

    /** The crate item for an ammo type, or null when that ammo has no crate. */
    public static net.minecraft.world.item.Item crate(net.minecraft.resources.ResourceLocation ammoId) {
        var holder = CRATES.get(ammoId);
        return holder == null ? null : holder.get();
    }

    public static final DeferredItem<?> PACKER =
            ITEMS.registerSimpleBlockItem("ammo_packer", ModBlocks.PACKER);

    public static final DeferredItem<?> LOADER =
            ITEMS.registerSimpleBlockItem("ammo_loader", ModBlocks.LOADER);

    public static final DeferredItem<?> ASSEMBLER =
            ITEMS.registerSimpleBlockItem("ammo_assembler", ModBlocks.ASSEMBLER);

    public static final DeferredItem<?> AMMO_BELT = ITEMS.register("ammo_belt",
            () -> new com.taczammobox.item.AmmoBeltItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    public static final DeferredItem<?> AMMO_CHAIN = ITEMS.register("ammo_chain",
            () -> new com.taczammobox.item.AmmoChainItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    public static final DeferredItem<?> SATELLITE_RACK = ITEMS.register("satellite_rack",
            () -> new com.taczammobox.item.SatelliteRackItem(
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    public static final java.util.Map<net.minecraft.resources.ResourceLocation,
            DeferredItem<?>> CRATES = new java.util.LinkedHashMap<>();

    public static void registerCrates() {
        for (com.taczammobox.AmmoType type : com.taczammobox.registry.AmmoTypes.all()) {
            var block = com.taczammobox.registry.ModBlocks.CRATES.get(type.ammoId());
            if (block == null) {
                continue;
            }
            CRATES.put(type.ammoId(), ITEMS.register("crate_" + type.itemName(),
                    () -> new com.taczammobox.item.CrateBlockItem(block.get(), type,
                            new net.minecraft.world.item.Item.Properties())));
        }
    }

    /** Same halo as the easter rack, but it eats real ammo instead of firing for free. */
    public static final DeferredItem<?> SATELLITE_RACK_UPKEEP = ITEMS.register("satellite_rack_upkeep",
            () -> new com.taczammobox.item.SatelliteRackItem(
                    new net.minecraft.world.item.Item.Properties().stacksTo(1), true));

    public static final DeferredItem<?> ENTITY_WHITELIST = ITEMS.register("entity_whitelist",
            () -> new com.taczammobox.item.EntityWhitelistItem(
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
