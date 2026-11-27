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
                        output.accept(ModItems.AMMO_BELT.get());
                        output.accept(ModItems.AMMO_CHAIN.get());
                        output.accept(ModItems.SATELLITE_RACK.get());
                        ModItems.CRATES.values().forEach(item -> output.accept(item.get()));
                        ModItems.AMMO_BOXES.values().forEach(item -> output.accept(item.get()));
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
