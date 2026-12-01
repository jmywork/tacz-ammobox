package com.taczammobox.compat;

import com.taczammobox.TaczAmmoBoxMod;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Drives the sentries that vanilla no longer ticks because they live in a plot. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class SableTickHandler {
    private SableTickHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SableCompat.present()) {
            return;
        }
        SableServer.tickAll(event.getServer());
    }
}
