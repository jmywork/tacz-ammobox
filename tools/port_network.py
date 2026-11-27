import pathlib

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")
net = base / "network"
net.mkdir(parents=True, exist_ok=True)

(net / "SettingsPacket.java").write_text('''package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.WasteSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-authoritative copy of the packing settings.
 *
 * <p>The 1.20.1 packet also carried the feature flags and the autofire tiers; those two
 * classes are still parked, so this version only syncs the waste/packer/loader values.</p>
 */
public record SettingsPacket(boolean waste, int packerTicks, int loaderTicks) implements CustomPacketPayload {

    public static final Type<SettingsPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, "settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SettingsPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, SettingsPacket::waste,
                    ByteBufCodecs.VAR_INT, SettingsPacket::packerTicks,
                    ByteBufCodecs.VAR_INT, SettingsPacket::loaderTicks,
                    SettingsPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SettingsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> WasteSettings.applyFromServer(
                packet.waste(), packet.packerTicks(), packet.loaderTicks()));
    }
}
''', encoding="utf-8", newline=NL)
print("SettingsPacket written")

(net / "ModNetwork.java").write_text('''package com.taczammobox.network;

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
''', encoding="utf-8", newline=NL)
print("ModNetwork written")

# main class: register the payloads
p = base / "TaczAmmoBoxMod.java"
t = p.read_text(encoding="utf-8")
if "ModNetwork.register" not in t:
    t = t.replace("        com.taczammobox.config.WasteSettings.load();",
                  "        com.taczammobox.network.ModNetwork.register(modBus);\n"
                  "        com.taczammobox.config.WasteSettings.load();")
    p.write_text(t, encoding="utf-8", newline=NL)
    print("network registered in the main class")

# login hook: push the settings once the player joins
hook = base / "event" / "PlayerJoinHandler.java"
hook.parent.mkdir(parents=True, exist_ok=True)
hook.write_text('''package com.taczammobox.event;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.network.ModNetwork;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Sends the server settings to a player as soon as they join. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class PlayerJoinHandler {
    private PlayerJoinHandler() {
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            ModNetwork.sendSettings(player);
        }
    }
}
''', encoding="utf-8", newline=NL)
print("login handler written")
