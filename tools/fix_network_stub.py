import pathlib
import shutil

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
src = wt / "src" / "main" / "java" / "com" / "taczammobox"
pending = wt / "src" / "pending" / "java" / "com" / "taczammobox"

# ---------------------------------------------------------------- park the packet layer
net_old = src / "network"
net_new = pending / "network"
if net_old.exists():
    net_new.parent.mkdir(parents=True, exist_ok=True)
    if net_new.exists():
        shutil.rmtree(net_new)
    shutil.move(str(net_old), str(net_new))
    print("network package parked")

# a temporary stand-in so the call sites keep compiling; the real CustomPacketPayload
# implementation comes with the machine port
stub_dir = src / "network"
stub_dir.mkdir(parents=True, exist_ok=True)
(stub_dir / "ModNetwork.java").write_text('''package com.taczammobox.network;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Client/server messages. The 1.20.1 implementation used SimpleChannel; NeoForge 1.21 wants
 * {@code CustomPacketPayload} records registered through {@code RegisterPayloadHandlersEvent}.
 * Until that port lands these are no-ops, so the hotkeys and config sync do nothing.
 */
public final class ModNetwork {
    private ModNetwork() {
    }

    public static void register() {
    }

    public static void sendFill() {
    }

    public static void sendFill(int slot, int containerId) {
    }

    public static void sendFocus(int entityId) {
    }

    public static void sendPack() {
    }

    public static void sendAssemblerTransfer(BlockPos pos, int index) {
    }

    public static void sendSettings(ServerPlayer player) {
    }

    public static void sendConfig(ServerPlayer player) {
    }

    public static void sendConfigReply(List<String> types) {
    }
}
''', encoding="utf-8", newline=NL)
print("ModNetwork stub written")

# ---------------------------------------------------------------- restore the real ClientSetup
(src / "client" / "ClientSetup.java").write_text('''package com.taczammobox.client;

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
print("ClientSetup restored")

# ---------------------------------------------------------------- event rename
for path in src.rglob("*.java"):
    t = path.read_text(encoding="utf-8")
    o = t
    t = t.replace("LivingHurtEvent", "LivingIncomingDamageEvent")
    t = t.replace("import net.neoforged.neoforge.network.NetworkHooks;" + NL, "")
    if t != o:
        path.write_text(t, encoding="utf-8", newline=NL)
print("event and import fixes applied")
