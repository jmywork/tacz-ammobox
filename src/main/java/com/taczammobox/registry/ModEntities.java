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

    public static final DeferredHolder<EntityType<?>, EntityType<com.taczammobox.entity.SatelliteGunEntity>> SATELLITE_GUN =
            ENTITIES.register("satellite_gun", () -> EntityType.Builder
                    .<com.taczammobox.entity.SatelliteGunEntity>of(
                            com.taczammobox.entity.SatelliteGunEntity::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(TaczAmmoBoxMod.MOD_ID + ":satellite_gun"));

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
