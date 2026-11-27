package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredBlock<Block> SENTRY_FRIENDLY = registerSentry("sentry_friendly");
    public static final DeferredBlock<Block> SENTRY_NEUTRAL = registerSentry("sentry_neutral");
    public static final DeferredBlock<Block> SENTRY_HOSTILE = registerSentry("sentry_hostile");

    private ModBlocks() {
    }

    private static DeferredBlock<Block> registerSentry(String name) {
        return BLOCKS.register(name, () -> new SentryBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
