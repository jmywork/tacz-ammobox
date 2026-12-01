package com.taczammobox.client;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.registry.ModEntities;
import com.taczammobox.registry.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.PACKER.get(), AmmoPackerScreen::new);
            MenuScreens.register(ModMenus.LOADER.get(), AmmoLoaderScreen::new);
            MenuScreens.register(ModMenus.ASSEMBLER.get(), AmmoAssemblerScreen::new);
            MenuScreens.register(ModMenus.SATELLITE_RACK.get(), SatelliteRackScreen::new);
            MenuScreens.register(ModMenus.TURRET.get(), com.taczammobox.client.SentryScreen::new);
            // Curios is optional; the renderer class is only touched when it is present.
            if (ModList.get().isLoaded("curios")) {
                AmmoBeltCurioRenderer.register();
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SATELLITE_GUN.get(), SatelliteGunRenderer::new);
        event.registerEntityRenderer(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorRenderer::new);
        
    }

    @SubscribeEvent
    public static void onRegisterBlockRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(com.taczammobox.registry.ModBlockEntities.TURRET.get(),
                com.taczammobox.client.SentryBlockRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(com.taczammobox.client.model.SentryModel.LAYER,
                com.taczammobox.client.model.SentryModel::createBodyLayer);
        // Render distances live in the sentry config file; load it once on the client.
        com.taczammobox.config.SentryConfig.load();
    }
}
