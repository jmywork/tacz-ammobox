package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Turret feedback sounds (the beeps are taken from Unturned's sentry_neutral). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, TaczAmmoBoxMod.MOD_ID);

    /** Single beep when a target is acquired. */
    public static final RegistryObject<SoundEvent> SENTRY_LOCK = register("sentry_lock");
    /** Two-step chirp when the turret switches to a different target. */
    public static final RegistryObject<SoundEvent> SENTRY_TRANSFER = register("sentry_transfer");
    /** Higher double beep when the target is lost. */
    public static final RegistryObject<SoundEvent> SENTRY_UNLOCK = register("sentry_unlock");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(TaczAmmoBoxMod.MOD_ID, name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
