package com.taczammobox.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Item NBT moved to the custom data component in 1.21; this keeps call sites short. */
public final class ItemData {
    private ItemData() {
    }

    /** A mutable copy of the stack's custom data (empty when it has none). */
    public static CompoundTag tagOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    public static void setTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /** Writes one value into the stack's custom data. */
    public static void put(ItemStack stack, String key, Tag value) {
        CompoundTag tag = tagOf(stack);
        tag.put(key, value);
        setTag(stack, tag);
    }

    public static void putInt(ItemStack stack, String key, int value) {
        CompoundTag tag = tagOf(stack);
        tag.putInt(key, value);
        setTag(stack, tag);
    }

    public static void remove(ItemStack stack, String key) {
        CompoundTag tag = tagOf(stack);
        tag.remove(key);
        setTag(stack, tag);
    }

    public static HolderLookup.Provider registries(ItemStack stack) {
        return net.minecraft.core.RegistryAccess.EMPTY;
    }
}
