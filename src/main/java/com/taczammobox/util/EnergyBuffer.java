package com.taczammobox.util;

import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.EnergyStorage;

/** A plain FE buffer with a whole-amount {@link #consume(int)} helper and NBT round-trip. */
public class EnergyBuffer extends EnergyStorage {

    public EnergyBuffer(int capacity) {
        super(Math.max(0, capacity), Math.max(0, capacity), Math.max(0, capacity));
    }

    /** Burns {@code amount} FE and returns true only when the full amount was available. */
    public boolean consume(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (getEnergyStored() < amount) {
            return false;
        }
        extractEnergy(amount, false);
        return true;
    }

    public void saveFe(CompoundTag tag, String key) {
        tag.putInt(key, getEnergyStored());
    }

    public void loadFe(CompoundTag tag, String key) {
        this.energy = Math.max(0, Math.min(this.capacity, tag.getInt(key)));
    }
}
