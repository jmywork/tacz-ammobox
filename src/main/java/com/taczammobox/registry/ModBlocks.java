package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlock;
import com.taczammobox.entity.SentryVariant;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    /** One decorative crate block per built-in ammo type. */
    public static final java.util.Map<net.minecraft.resources.ResourceLocation,
            DeferredBlock<Block>> CRATES = new java.util.LinkedHashMap<>();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredBlock<Block> SENTRY_FRIENDLY = registerSentry("sentry_friendly", SentryVariant.FRIENDLY);
    public static final DeferredBlock<Block> SENTRY_NEUTRAL = registerSentry("sentry_neutral", SentryVariant.NEUTRAL);
    public static final DeferredBlock<Block> SENTRY_HOSTILE = registerSentry("sentry_hostile", SentryVariant.HOSTILE);

    public static final DeferredBlock<Block> PACKER = BLOCKS.register("ammo_packer",
            () -> new com.taczammobox.block.AmmoPackerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> LOADER = BLOCKS.register("ammo_loader",
            () -> new com.taczammobox.block.AmmoLoaderBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> ASSEMBLER = BLOCKS.register("ammo_assembler",
            () -> new com.taczammobox.block.AmmoAssemblerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<Block> BOX_PILE = BLOCKS.register("box_pile",
            () -> new com.taczammobox.block.AmmoBoxPileBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.8F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredBlock<Block> DYNAMIC_CRATE = BLOCKS.register("crate_dynamic",
            () -> new com.taczammobox.block.DynamicCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.2F)
                    .sound(SoundType.WOOD)));

    private ModBlocks() {
    }

    private static DeferredBlock<Block> registerSentry(String name, SentryVariant variant) {
        return BLOCKS.register(name, () -> new SentryBlock(variant, BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()));
    }

    /** Called from the main class once the ammo table is known. */
    public static void registerCrates() {
        for (com.taczammobox.AmmoType type : AmmoTypes.all()) {
            CRATES.put(type.ammoId(), BLOCKS.register("crate_" + type.itemName(),
                    () -> new com.taczammobox.block.CrateBlock(type, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(1.2F)
                            .sound(SoundType.WOOD))));
        }
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
