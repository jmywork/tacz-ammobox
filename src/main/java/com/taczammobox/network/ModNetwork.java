package com.taczammobox.network;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.compat.ConfigCheck;
import com.taczammobox.config.WasteSettings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;

public final class ModNetwork {
    /**
     * Protocol id: the mod version itself, so no two releases (or differently built
     * development jars) can ever talk to each other. Mixed versions are refused at
     * handshake time instead of misbehaving later.
     */
    private static final String VERSION = modVersion();

    private static String modVersion() {
        return net.minecraftforge.fml.ModList.get()
                .getModContainerById(TaczAmmoBoxMod.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczAmmoBoxMod.MOD_ID, "main"),
            () -> VERSION,
            VERSION::equals,
            VERSION::equals);

    private ModNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(FillPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FillPacket::encode)
                .decoder(FillPacket::decode)
                .consumerMainThread((message, contextSupplier) -> {
                    var context = contextSupplier.get();
                    message.handle(context.getSender());
                    context.setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(SettingsPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SettingsPacket::encode)
                .decoder(SettingsPacket::decode)
                .consumerMainThread(SettingsPacket::handle)
                .add();

        CHANNEL.messageBuilder(SentryAnglesPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SentryAnglesPacket::encode)
                .decoder(SentryAnglesPacket::decode)
                .consumerMainThread(SentryAnglesPacket::handle)
                .add();

        CHANNEL.messageBuilder(ConfigReplyPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ConfigReplyPacket::encode)
                .decoder(ConfigReplyPacket::decode)
                .consumerMainThread(ConfigReplyPacket::handle)
                .add();

        CHANNEL.messageBuilder(ConfigSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ConfigSyncPacket::encode)
                .decoder(ConfigSyncPacket::decode)
                .consumerMainThread(ConfigSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(AssemblerTransferPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AssemblerTransferPacket::encode)
                .decoder(AssemblerTransferPacket::decode)
                .consumerMainThread((message, contextSupplier) -> {
                    var context = contextSupplier.get();
                    message.handle(context.getSender());
                    context.setPacketHandled(true);
                })
                .add();

        CHANNEL.messageBuilder(FocusTargetPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(FocusTargetPacket::encode)
                .decoder(FocusTargetPacket::decode)
                .consumerMainThread(FocusTargetPacket::handle)
                .add();

        CHANNEL.messageBuilder(SortPacket.class, id, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SortPacket::encode)
                .decoder(SortPacket::decode)
                .consumerMainThread((message, contextSupplier) -> {
                    var context = contextSupplier.get();
                    message.handle(context.getSender());
                    context.setPacketHandled(true);
                })
                .add();
    }

    public static void sendFill() {
        sendFill(-1, -1);
    }

    public static void sendFill(int slot, int containerId) {
        CHANNEL.sendToServer(new FillPacket(slot, containerId));
    }

    public static void sendFocus(int entityId) {
        CHANNEL.sendToServer(new FocusTargetPacket(entityId));
    }

    public static void sendPack() {
        CHANNEL.sendToServer(new SortPacket());
    }

    public static void sendAssemblerTransfer(net.minecraft.core.BlockPos pos,
                                             net.minecraft.resources.ResourceLocation recipeId,
                                             boolean maxTransfer) {
        CHANNEL.sendToServer(new AssemblerTransferPacket(pos, recipeId, maxTransfer));
    }

    public static void sendSettings(ServerPlayer player) {
        var tiers = com.taczammobox.util.AutoFireTier.all();
        int count = Math.min(com.taczammobox.util.AutoFireTier.TIER_COUNT, tiers.size());
        int[] capacities = new int[count];
        int[] rpms = new int[count];
        boolean[] infinite = new boolean[count];
        for (int i = 0; i < count; i++) {
            capacities[i] = tiers.get(i).capacity();
            rpms[i] = tiers.get(i).rpm();
            infinite[i] = tiers.get(i).isInfinite();
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SettingsPacket(
                WasteSettings.waste(), WasteSettings.packerTicks(), WasteSettings.loaderTicks(),
                com.taczammobox.config.FeatureFlags.autoFire(),
                com.taczammobox.config.FeatureFlags.capacityOverride(),
                com.taczammobox.config.FeatureFlags.rpmOverride(),
                com.taczammobox.config.FeatureFlags.belt(),
                com.taczammobox.config.FeatureFlags.easterEggTab(),
                com.taczammobox.config.FeatureFlags.createCompat(),
                com.taczammobox.config.FeatureFlags.safeMode(),
                capacities, rpms, infinite));
    }

    public static void sendConfig(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ConfigSyncPacket(ConfigCheck.snapshot()));
    }

    public static void sendConfigReply(List<String> types) {
        CHANNEL.sendToServer(new ConfigReplyPacket(types));
    }
}
