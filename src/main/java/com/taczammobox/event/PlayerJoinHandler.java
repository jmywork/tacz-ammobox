package com.taczammobox.event;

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

    /** Per-player cooldown state must not outlive the session. */
    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        com.taczammobox.network.PayloadCooldown.clear(event.getEntity().getUUID());
    }
}
