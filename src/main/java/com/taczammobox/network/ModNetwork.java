package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Network entry point.
 *
 * <p>NeoForge 1.21 replaced {@code SimpleChannel} with {@code CustomPacketPayload} records
 * registered through {@link RegisterPayloadHandlersEvent}. Only the settings sync is ported
 * so far; the fill/sort/focus packets come back with the features that send them.</p>
 */
public final class ModNetwork {
    /**
     * Protocol id: the mod version itself, so no two releases can ever talk to each
     * other. NeoForge refuses the handshake when the versions differ.
     */
    private static final String VERSION = modVersion();

    private static String modVersion() {
        return net.neoforged.fml.ModList.get()
                .getModContainerById(TaczAmmoBoxMod.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    private ModNetwork() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(SentryAnglesPacket.TYPE, SentryAnglesPacket.STREAM_CODEC,
                SentryAnglesPacket::handle);
        registrar.playToClient(SettingsPacket.TYPE, SettingsPacket.STREAM_CODEC,
                SettingsPacket::handle);
        registrar.playToServer(SortPacket.TYPE, SortPacket.STREAM_CODEC, SortPacket::handle);
        registrar.playToServer(FillPacket.TYPE, FillPacket.STREAM_CODEC, FillPacket::handle);
        registrar.playToServer(FocusTargetPacket.TYPE, FocusTargetPacket.STREAM_CODEC,
                FocusTargetPacket::handle);
        registrar.playToServer(AssemblerTransferPacket.TYPE, AssemblerTransferPacket.STREAM_CODEC,
                AssemblerTransferPacket::handle);
    }

    /** Fill from the main hand (no container slot). */
    public static void sendFill() {
        sendFill(-1, -1);
    }

    /** One-key packing of loose ammo into boxes. */
    public static void sendPack() {
        PacketDistributor.sendToServer(new SortPacket());
    }

    /** Focus ping for the satellite rack: mark the target under the crosshair. */
    public static void sendFocus(int entityId) {
        PacketDistributor.sendToServer(new FocusTargetPacket(entityId));
    }

    /** Asks the server to fill the held item or the hovered slot. */
    public static void sendFill(int slot, int containerId) {
        PacketDistributor.sendToServer(new FillPacket(slot, containerId));
    }

    /** Asks the server to move one assembler recipe's ingredients into the machine. */
    public static void sendAssemblerTransfer(net.minecraft.core.BlockPos pos,
                                             net.minecraft.resources.ResourceLocation recipeId,
                                             boolean maxTransfer) {
        PacketDistributor.sendToServer(new AssemblerTransferPacket(pos, recipeId, maxTransfer));
    }

    /** Pushes the server settings to one player. */
    public static void sendSettings(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SettingsPacket(
                com.taczammobox.config.WasteSettings.waste(),
                com.taczammobox.config.WasteSettings.packerTicks(),
                com.taczammobox.config.WasteSettings.loaderTicks()));
    }
}
