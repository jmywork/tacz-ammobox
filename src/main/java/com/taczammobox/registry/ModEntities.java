package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.entity.SentryAnchorEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SentryAnchorEntity>> SENTRY_ANCHOR =
            ENTITIES.register("sentry_anchor", () -> EntityType.Builder
                    .<SentryAnchorEntity>of(SentryAnchorEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .noSummon()
                    .clientTrackingRange(32)
                    .updateInterval(10)
                    .build(TaczAmmoBoxMod.MOD_ID + ":sentry_anchor"));

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
