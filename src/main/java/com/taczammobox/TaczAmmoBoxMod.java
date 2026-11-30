package com.taczammobox;

import com.taczammobox.compat.AutoFirePack;
import com.taczammobox.crafting.AttachmentIngredientSerializer;
import com.taczammobox.compat.CompatSelfCheck;
import com.taczammobox.config.AmmoFactorySettings;
import com.taczammobox.config.FeatureFlags;
import com.taczammobox.config.WasteSettings;
import com.taczammobox.util.AutoFireTier;
import com.taczammobox.network.ModNetwork;
import com.taczammobox.registry.AmmoTypes;
import com.taczammobox.registry.ModBlockEntities;
import com.taczammobox.registry.ModBlocks;
import com.taczammobox.registry.ModCreativeTabs;
import com.taczammobox.registry.ModEntities;
import com.taczammobox.registry.ModItems;
import com.taczammobox.registry.ModMenus;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(TaczAmmoBoxMod.MOD_ID)
public class TaczAmmoBoxMod {
    public static final String MOD_ID = "taczammobox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TaczAmmoBoxMod(FMLJavaModLoadingContext context) {
        // Must run before ModItems is loaded: item ids have to exist at registry time.
        CraftingHelper.register(AttachmentIngredientSerializer.ID, AttachmentIngredientSerializer.INSTANCE);
        AmmoTypes.init();
        WasteSettings.load();
        FeatureFlags.load();
        com.taczammobox.config.EnergySettings.load();
        com.taczammobox.config.ConfigFile.save();
        AutoFireTier.init();
        AmmoFactorySettings.load();
        CompatSelfCheck.run();
        LOGGER.info("[taczammobox] features: {}", FeatureFlags.describe());
        // TACZ scans <game dir>/tacz for gun packs at startup, so the attachment pack
        // has to be on disk before the resource reload.
        if (FeatureFlags.autoFire()) {
            AutoFirePack.install();
        }

        IEventBus modBus = context.getModEventBus();
        ModNetwork.register();
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModEntities.register(modBus);
        ModMenus.register(modBus);
        ModCreativeTabs.register(modBus);
        com.taczammobox.registry.ModSounds.register(modBus);
        com.taczammobox.config.SentryConfig.load();
    }
}
