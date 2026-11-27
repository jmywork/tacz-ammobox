package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.menu.SentryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SentryMenu>> SENTRY =
            MENUS.register("sentry", () -> IMenuTypeExtension.create(SentryMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<com.taczammobox.menu.AmmoPackerMenu>> PACKER =
            MENUS.register("ammo_packer", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new com.taczammobox.menu.AmmoPackerMenu(id, inventory,
                            (com.taczammobox.block.AmmoPackerBlockEntity) inventory.player.level()
                                    .getBlockEntity(buffer.readBlockPos()))));

    public static final DeferredHolder<MenuType<?>, MenuType<com.taczammobox.menu.AmmoLoaderMenu>> LOADER =
            MENUS.register("ammo_loader", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new com.taczammobox.menu.AmmoLoaderMenu(id, inventory,
                            (com.taczammobox.block.AmmoLoaderBlockEntity) inventory.player.level()
                                    .getBlockEntity(buffer.readBlockPos()))));

    public static final DeferredHolder<MenuType<?>, MenuType<com.taczammobox.menu.AmmoAssemblerMenu>> ASSEMBLER =
            MENUS.register("ammo_assembler", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> {
                        var be = inventory.player.level().getBlockEntity(buffer.readBlockPos());
                        if (be instanceof com.taczammobox.block.AmmoAssemblerBlockEntity assembler) {
                            return new com.taczammobox.menu.AmmoAssemblerMenu(id, inventory, assembler,
                                    assembler.getData());
                        }
                        return null;
                    }));

    public static final DeferredHolder<MenuType<?>, MenuType<com.taczammobox.menu.SatelliteRackMenu>> SATELLITE_RACK =
            MENUS.register("satellite_rack", () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new com.taczammobox.menu.SatelliteRackMenu(id, inventory)));

    private ModMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
