package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.entity.SentryAnchorEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/** Default attributes must be registered through this event, not in the constructor. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModAttributes {
    private ModAttributes() {
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorEntity.createAttributes().build());
    }
}
