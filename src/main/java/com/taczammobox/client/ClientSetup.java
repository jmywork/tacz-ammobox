package com.taczammobox.client;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.client.model.SentryModel;
import com.taczammobox.registry.ModBlockEntities;
import com.taczammobox.registry.ModEntities;
import com.taczammobox.registry.ModItems;
import com.taczammobox.registry.ModMenus;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client-only wiring: renderers, menu screen, model layer and the item renderer. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private static SentryItemRenderer itemRenderer;

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SENTRY.get(), SentryBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorRenderer::new);
        event.registerEntityRenderer(ModEntities.SATELLITE_GUN.get(),
                com.taczammobox.client.SatelliteGunRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SentryModel.LAYER, SentryModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SENTRY.get(), SentryScreen::new);
        event.register(ModMenus.PACKER.get(), com.taczammobox.client.AmmoPackerScreen::new);
        event.register(ModMenus.LOADER.get(), com.taczammobox.client.AmmoLoaderScreen::new);
        event.register(ModMenus.ASSEMBLER.get(), com.taczammobox.client.AmmoAssemblerScreen::new);
        event.register(ModMenus.SATELLITE_RACK.get(),
                com.taczammobox.client.SatelliteRackScreen::new);
    }

    /** Curios may be absent: only touch its classes when the mod is actually loaded. */
    @SubscribeEvent
    public static void clientSetup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
                AmmoBeltCurioRenderer.register();
            }
        });
    }

    @SubscribeEvent
    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (itemRenderer == null) {
                    itemRenderer = new SentryItemRenderer();
                }
                return itemRenderer;
            }
        }, ModItems.SENTRY_FRIENDLY.get(), ModItems.SENTRY_NEUTRAL.get(), ModItems.SENTRY_HOSTILE.get());
    }
}
