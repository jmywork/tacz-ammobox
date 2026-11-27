import pathlib
import re

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- ItemData helpers
u = base / "util" / "ItemData.java"
u.write_text('''package com.taczammobox.util;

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
''', encoding="utf-8", newline=NL)
print("ItemData helpers extended")

# ---------------------------------------------------------------- rewrite the rack call sites
targets = [
    base / "item" / "SatelliteRackItem.java",
    base / "menu" / "SatelliteRackMenu.java",
    base / "util" / "SatelliteRackManager.java",
]

get_or_create = re.compile(r"(\w+)\.getOrCreateTag\(\)\.put\(([^,]+),\s*([^;]+)\);")
get_tag = re.compile(r"(\w+)\.getTag\(\)")
get_or_create_read = re.compile(r"(\w+)\.getOrCreateTag\(\)")

for path in targets:
    if not path.exists():
        continue
    t = path.read_text(encoding="utf-8")
    t = get_or_create.sub(lambda m: f"com.taczammobox.util.ItemData.put({m.group(1)}, {m.group(2)}, {m.group(3)});", t)
    t = get_tag.sub(lambda m: f"com.taczammobox.util.ItemData.tagOf({m.group(1)})", t)
    t = get_or_create_read.sub(lambda m: f"com.taczammobox.util.ItemData.tagOf({m.group(1)})", t)
    path.write_text(t, encoding="utf-8", newline=NL)
    print("rewrote", path.name)
