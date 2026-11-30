package com.taczammobox;

import com.mojang.logging.LogUtils;
import com.taczammobox.registry.ModAttributes;
import com.taczammobox.registry.ModBlockEntities;
import com.taczammobox.registry.ModBlocks;
import com.taczammobox.registry.ModCreativeTabs;
import com.taczammobox.registry.ModEntities;
import com.taczammobox.registry.ModItems;
import com.taczammobox.registry.ModMenus;
import com.taczammobox.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(TaczAmmoBoxMod.MOD_ID)
public class TaczAmmoBoxMod {
    public static final String MOD_ID = "taczammobox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TaczAmmoBoxMod(IEventBus modBus, ModContainer container) {
        LOGGER.info("[taczammobox] loading on 1.21.1 / NeoForge");
        // the tier table has to exist before the attachment pack is written
        com.taczammobox.util.AutoFireTier.init();
        try {
            com.taczammobox.registry.AmmoTypes.init();
        } catch (Throwable throwable) {
            // a broken ammo table must not take the whole mod down
            LOGGER.error("[taczammobox] ammo type table failed to load", throwable);
        }
        // TACZ scans <game dir>/tacz at startup, so the attachment pack must be on disk
        // before the resource reload.
        if (com.taczammobox.config.FeatureFlags.autoFire()) {
            com.taczammobox.compat.AutoFirePack.install();
        }
        ModBlocks.registerCrates();
        ModBlocks.register(modBus);
        ModItems.registerCrates();
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModEntities.register(modBus);
        ModMenus.register(modBus);
        ModSounds.register(modBus);
        ModCreativeTabs.register(modBus);
        com.taczammobox.crafting.ModIngredients.register(modBus);
        modBus.addListener(this::registerCapabilities);
        com.taczammobox.network.ModNetwork.register(modBus);
        com.taczammobox.config.WasteSettings.load();
        com.taczammobox.config.FeatureFlags.load();
        com.taczammobox.config.EnergySettings.load();
        com.taczammobox.config.ConfigFile.save();
        com.taczammobox.config.AmmoFactorySettings.load();
        com.taczammobox.config.SentryConfig.load();
    }

    private void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SENTRY.get(),
                (sentry, side) -> sentry);
    }
}
