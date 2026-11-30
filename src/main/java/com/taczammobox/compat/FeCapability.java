package com.taczammobox.compat;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.FeatureFlags;
import com.taczammobox.util.EnergyBuffer;
import com.taczammobox.util.FePower;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Exposes every {@link FePower.Consumer} block entity as a Forge Energy receiver.
 *
 * <p>Capabilities are attached centrally instead of overriding {@code getCapability} in
 * six block entities. While the energy feature is off nothing is attached at all, so
 * cables and pipes simply see no energy handler.</p>
 */
@Mod.EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class FeCapability {

    private FeCapability() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<BlockEntity> event) {
        if (!FeatureFlags.energy()) {
            return;
        }
        if (event.getObject() instanceof FePower.Consumer consumer) {
            event.addCapability(new ResourceLocation(TaczAmmoBoxMod.MOD_ID, "energy"),
                    new Provider(consumer));
        }
    }

    private static final class Provider implements ICapabilityProvider {
        private final LazyOptional<IEnergyStorage> optional;

        private Provider(FePower.Consumer consumer) {
            EnergyBuffer buffer = consumer.energyBuffer();
            this.optional = LazyOptional.of(() -> buffer);
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return capability == ForgeCapabilities.ENERGY ? this.optional.cast() : LazyOptional.empty();
        }
    }
}
