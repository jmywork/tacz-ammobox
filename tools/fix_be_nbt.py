import pathlib
import re

p = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\block\SentryBlockEntity.java")
t = p.read_text(encoding="utf-8")

# 1) imports that no longer exist in NeoForge 1.21
for line in (
    "import net.neoforged.neoforge.capabilities.Capability;\n",
    "import net.neoforged.neoforge.capabilities.ForgeCapabilities;\n",
    "import net.neoforged.neoforge.common.util.LazyOptional;\n",
):
    t = t.replace(line, "")
t = t.replace("import net.minecraft.nbt.CompoundTag;",
              "import net.minecraft.core.HolderLookup;\nimport net.minecraft.nbt.CompoundTag;")

# 2) the LazyOptional handler is gone: capabilities are registered from the mod bus now
t = t.replace("    private final LazyOptional<IItemHandlerModifiable> handler = LazyOptional.of(() -> this);\n", "")

cap_block = """    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handler.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.handler.invalidate();
    }

"""
t = t.replace(cap_block, "")

# 3) 1.21 NBT signatures carry a registry lookup
t = t.replace("protected void saveAdditional(CompoundTag tag) {",
              "protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {")
t = t.replace("        super.saveAdditional(tag);", "        super.saveAdditional(tag, registries);")
t = t.replace("    public void load(CompoundTag tag) {\n        super.load(tag);",
              "    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {\n"
              "        super.loadAdditional(tag, registries);")
t = t.replace("this.items.serializeNBT()", "this.items.serializeNBT(registries)")
t = t.replace("this.items.deserializeNBT(tag.getCompound(\"Items\"));",
              "this.items.deserializeNBT(registries, tag.getCompound(\"Items\"));")
t = t.replace("public CompoundTag getUpdateTag() {", "public CompoundTag getUpdateTag(HolderLookup.Provider registries) {")
t = t.replace("tag.put(\"Gun\", gun().save(new CompoundTag()));",
              "tag.put(\"Gun\", gun().save(registries, new CompoundTag()));")
t = t.replace("this.items.setStackInSlot(0, ItemStack.of(tag.getCompound(\"Gun\")));",
              "net.minecraft.world.item.ItemStack.parse(registries, tag.getCompound(\"Gun\"))\n"
              "                    .ifPresent(parsed -> this.items.setStackInSlot(0, parsed));")

# 4) renamed registry holder
t = t.replace("ModBlockEntities.TURRET.get()", "ModBlockEntities.SENTRY.get()")

p.write_text(t, encoding="utf-8", newline="\n")
print("block entity patched")

# main class: register the item handler capability
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\TaczAmmoBoxMod.java")
m = main.read_text(encoding="utf-8")
m = m.replace("""        ModCreativeTabs.register(modBus);""",
"""        ModCreativeTabs.register(modBus);
        modBus.addListener(this::registerCapabilities);""")
m = m.replace("""        com.taczammobox.config.SentryConfig.load();
    }
}""",
"""        com.taczammobox.config.SentryConfig.load();
    }

    private void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SENTRY.get(),
                (sentry, side) -> sentry);
    }
}""")
main.write_text(m, encoding="utf-8", newline="\n")
print("capability registration added")
