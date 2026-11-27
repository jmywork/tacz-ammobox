package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sentry feedback sounds. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_LOCK = register("sentry_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_TRANSFER = register("sentry_transfer");
    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_UNLOCK = register("sentry_unlock");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
