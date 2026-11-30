package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.taczammobox"))
                    .icon(() -> new ItemStack(ModItems.SENTRY_FRIENDLY.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SENTRY_FRIENDLY.get());
                        output.accept(ModItems.SENTRY_NEUTRAL.get());
                        output.accept(ModItems.SENTRY_HOSTILE.get());
                        output.accept(ModItems.PACKER.get());
                        output.accept(ModItems.LOADER.get());
                        output.accept(ModItems.ASSEMBLER.get());
                        // production rack: it consumes real ammo
                        output.accept(ModItems.SATELLITE_RACK_UPKEEP.get());
                        output.accept(ModItems.ENTITY_WHITELIST.get());

                        // craftable auto-fire magazines sit with the machines
                        for (com.taczammobox.util.AutoFireTier tier : com.taczammobox.util.AutoFireTier.all()) {
                            if (!tier.isEasterEgg()) {
                                output.accept(attachmentOf(tier));
                            }
                        }

                        // toys and the easter-egg magazine, kept apart from the production items
                        if (com.taczammobox.config.FeatureFlags.easterEggTab()) {
                            output.accept(ModItems.AMMO_BELT.get());
                            output.accept(ModItems.AMMO_CHAIN.get());
                            output.accept(ModItems.SATELLITE_RACK.get());
                            for (com.taczammobox.util.AutoFireTier tier : com.taczammobox.util.AutoFireTier.all()) {
                                if (tier.isEasterEgg()) {
                                    output.accept(attachmentOf(tier));
                                }
                            }
                        }

                        ModItems.AMMO_BOXES.values().forEach(box -> output.accept(box.get()));
                        ModItems.CRATES.values().forEach(crate -> output.accept(crate.get()));
                    })
                    .build());

    private ModCreativeTabs() {
    }

    private static net.minecraft.world.item.ItemStack attachmentOf(
            com.taczammobox.util.AutoFireTier tier) {
        var attachment = com.tacz.guns.api.item.builder.AttachmentItemBuilder.create()
                .setId(tier.id()).build();
        return attachment == null ? net.minecraft.world.item.ItemStack.EMPTY : attachment;
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
