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
    private static final String VERSION = "1";

    private ModNetwork() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(SettingsPacket.TYPE, SettingsPacket.STREAM_CODEC,
                SettingsPacket::handle);
    }

    /** Pushes the server settings to one player. */
    public static void sendSettings(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SettingsPacket(
                com.taczammobox.config.WasteSettings.waste(),
                com.taczammobox.config.WasteSettings.packerTicks(),
                com.taczammobox.config.WasteSettings.loaderTicks()));
    }
}
