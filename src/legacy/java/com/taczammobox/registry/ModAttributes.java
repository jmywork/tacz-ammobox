package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Default attributes must be registered through this event, not in the constructor. */
@Mod.EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModAttributes {
    private ModAttributes() {
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SENTRY_ANCHOR.get(),
                com.taczammobox.entity.SentryAnchorEntity.createAttributes().build());
    }
}
