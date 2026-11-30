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
 *
 * <p>The provider never captures the buffer itself: the attach event can fire before a
 * block entity's constructor body has run (the sentry creates its buffer there), and a
 * captured {@code null} makes {@code LazyOptional} throw later. The forwarded storage
 * resolves the buffer on every call and falls back to an empty one.</p>
 */
@Mod.EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class FeCapability {
    private static final EnergyBuffer EMPTY = new EnergyBuffer(0);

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
            this.optional = LazyOptional.of(() -> new Forwarding(consumer));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return capability == ForgeCapabilities.ENERGY ? this.optional.cast() : LazyOptional.empty();
        }
    }

    /** Delegates to the block entity's buffer at call time, never holding a stale null. */
    private static final class Forwarding implements IEnergyStorage {
        private final FePower.Consumer consumer;

        private Forwarding(FePower.Consumer consumer) {
            this.consumer = consumer;
        }

        private EnergyBuffer buffer() {
            EnergyBuffer buffer = this.consumer.energyBuffer();
            return buffer == null ? EMPTY : buffer;
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return buffer().receiveEnergy(amount, simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return buffer().extractEnergy(amount, simulate);
        }

        @Override
        public int getEnergyStored() {
            return buffer().getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return buffer().getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return buffer().canExtract();
        }

        @Override
        public boolean canReceive() {
            return buffer().canReceive();
        }
    }
}
