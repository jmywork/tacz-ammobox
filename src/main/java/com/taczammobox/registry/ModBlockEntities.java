package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SentryBlockEntity>> SENTRY =
            BLOCK_ENTITIES.register("sentry", () -> BlockEntityType.Builder.of(SentryBlockEntity::new,
                    ModBlocks.SENTRY_FRIENDLY.get(),
                    ModBlocks.SENTRY_NEUTRAL.get(),
                    ModBlocks.SENTRY_HOSTILE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.AmmoPackerBlockEntity>> PACKER =
            BLOCK_ENTITIES.register("ammo_packer", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.AmmoPackerBlockEntity::new, ModBlocks.PACKER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.AmmoLoaderBlockEntity>> LOADER =
            BLOCK_ENTITIES.register("ammo_loader", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.AmmoLoaderBlockEntity::new, ModBlocks.LOADER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.AmmoAssemblerBlockEntity>> ASSEMBLER =
            BLOCK_ENTITIES.register("ammo_assembler", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.AmmoAssemblerBlockEntity::new, ModBlocks.ASSEMBLER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.AmmoBoxPileBlockEntity>> BOX_PILE =
            BLOCK_ENTITIES.register("box_pile", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.AmmoBoxPileBlockEntity::new, ModBlocks.BOX_PILE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.DynamicCrateBlockEntity>> DYNAMIC_CRATE =
            BLOCK_ENTITIES.register("crate_dynamic", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.DynamicCrateBlockEntity::new, ModBlocks.DYNAMIC_CRATE.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
