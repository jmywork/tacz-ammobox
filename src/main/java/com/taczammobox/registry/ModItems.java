package com.taczammobox.registry;

import com.taczammobox.AmmoType;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.WasteSettings;
import com.taczammobox.item.AmmoBeltItem;
import com.taczammobox.item.AmmoChainItem;
import com.taczammobox.item.AmmoBoxItem;
import com.taczammobox.item.CrateBlockItem;
import com.taczammobox.item.DynamicCrateBlockItem;
import com.taczammobox.item.SatelliteRackItem;
import com.taczammobox.entity.SentryVariant;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TaczAmmoBoxMod.MOD_ID);

    /** Resolved by {@link AmmoTypes#init()} before this class is first touched. */
    public static final List<AmmoType> TYPES = AmmoTypes.all();

    public static final Map<ResourceLocation, RegistryObject<Item>> BOXES = new LinkedHashMap<>();
    public static final Map<ResourceLocation, RegistryObject<Item>> CRATES = new LinkedHashMap<>();

    /**
     * Hidden model anchors. Ammo types added through the config have no static
     * model file; the client fallback copies these baked models onto them.
     */
    public static final RegistryObject<Item> ENTITY_WHITELIST =
            ITEMS.register("entity_whitelist", () -> new com.taczammobox.item.EntityWhitelistItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BOX_GENERIC =
            ITEMS.register("box_generic", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CRATE_GENERIC =
            ITEMS.register("crate_generic", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PACKER =
            ITEMS.register("ammo_packer", () -> new BlockItem(ModBlocks.PACKER.get(), new Item.Properties()));

    public static final RegistryObject<Item> LOADER =
            ITEMS.register("ammo_loader", () -> new BlockItem(ModBlocks.LOADER.get(), new Item.Properties()));

    public static final RegistryObject<Item> ASSEMBLER =
            ITEMS.register("ammo_assembler", () -> new BlockItem(ModBlocks.ASSEMBLER.get(), new Item.Properties()));

    public static final RegistryObject<Item> AMMO_BELT =
            ITEMS.register("ammo_belt", () -> new AmmoBeltItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> AMMO_CHAIN =
            ITEMS.register("ammo_chain", () -> new AmmoChainItem(new Item.Properties().stacksTo(1)));

    /** Easter egg: the halo of guns that fires with the wearer. */
    public static final RegistryObject<Item> SATELLITE_RACK =
            ITEMS.register("satellite_rack", () -> new SatelliteRackItem(new Item.Properties().stacksTo(1)));

    /** Same halo, but it eats real ammo instead of firing for free. */
    public static final RegistryObject<Item> SATELLITE_RACK_UPKEEP =
            ITEMS.register("satellite_rack_upkeep",
                    () -> new SatelliteRackItem(new Item.Properties().stacksTo(1), true));

    /** The three turrets: same body, different paint and different target rules. */
    public static final RegistryObject<Item> SENTRY_FRIENDLY =
            ITEMS.register("sentry_friendly",
                    () -> new com.taczammobox.item.SentryBlockItem(ModBlocks.SENTRY_FRIENDLY.get(), SentryVariant.FRIENDLY, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SENTRY_NEUTRAL =
            ITEMS.register("sentry_neutral",
                    () -> new com.taczammobox.item.SentryBlockItem(ModBlocks.SENTRY_NEUTRAL.get(), SentryVariant.NEUTRAL, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SENTRY_HOSTILE =
            ITEMS.register("sentry_hostile",
                    () -> new com.taczammobox.item.SentryBlockItem(ModBlocks.SENTRY_HOSTILE.get(), SentryVariant.HOSTILE, new Item.Properties().stacksTo(1)));


    static {
        for (AmmoType type : TYPES) {
            BOXES.put(type.ammoId(), ITEMS.register("box_" + type.itemName(),
                    () -> new AmmoBoxItem(type, new Item.Properties().stacksTo(WasteSettings.boxStackSize()))));
            if (ModBlocks.CRATES.containsKey(type.ammoId())) {
                CRATES.put(type.ammoId(), ITEMS.register("crate_" + type.itemName(),
                        () -> new CrateBlockItem(ModBlocks.CRATES.get(type.ammoId()).get(), type,
                                new Item.Properties().stacksTo(WasteSettings.crateStackSize()))));
            } else {
                // Config-added types share one dynamic crate block; the type is stored in its block entity.
                CRATES.put(type.ammoId(), ITEMS.register("crate_" + type.itemName(),
                        () -> new DynamicCrateBlockItem(ModBlocks.DYNAMIC_CRATE.get(), type,
                                new Item.Properties().stacksTo(WasteSettings.crateStackSize()))));
            }
        }
    }

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    public static Item box(ResourceLocation ammoId) {
        RegistryObject<Item> item = BOXES.get(ammoId);
        return item == null ? null : item.get();
    }

    public static Item crate(ResourceLocation ammoId) {
        RegistryObject<Item> item = CRATES.get(ammoId);
        return item == null ? null : item.get();
    }
}
