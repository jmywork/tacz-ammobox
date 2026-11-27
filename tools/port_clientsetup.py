import pathlib

NL = chr(10)
java = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

(java / "client" / "ClientSetup.java").write_text('''package com.taczammobox.client;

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
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SentryModel.LAYER, SentryModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.SENTRY.get(), SentryScreen::new);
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
''', encoding="utf-8", newline=NL)
print("ClientSetup written")
