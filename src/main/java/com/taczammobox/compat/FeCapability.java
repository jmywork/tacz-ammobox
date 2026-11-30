package com.taczammobox.compat;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.config.FeatureFlags;
import com.taczammobox.registry.ModBlockEntities;
import com.taczammobox.util.EnergyBuffer;
import com.taczammobox.util.FePower;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Exposes the machines and sentries as Forge Energy receivers.
 *
 * <p>NeoForge registers block-entity capabilities up front, so all four block entity types
 * are registered here and the forwarding storage reports an empty buffer while
 * {@code [features] energy} is off.</p>
 */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FeCapability {
    private static final EnergyBuffer EMPTY = new EnergyBuffer(0);

    private FeCapability() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.PACKER.get(),
                (blockEntity, side) -> new Forwarding(blockEntity));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.LOADER.get(),
                (blockEntity, side) -> new Forwarding(blockEntity));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ASSEMBLER.get(),
                (blockEntity, side) -> new Forwarding(blockEntity));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.SENTRY.get(),
                (blockEntity, side) -> new Forwarding(blockEntity));
    }

    /** Delegates to the block entity's buffer, or reports nothing while energy is off. */
    private static final class Forwarding implements IEnergyStorage {
        private final FePower.Consumer consumer;

        private Forwarding(FePower.Consumer consumer) {
            this.consumer = consumer;
        }

        private EnergyBuffer buffer() {
            if (!FeatureFlags.energy()) {
                return EMPTY;
            }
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
