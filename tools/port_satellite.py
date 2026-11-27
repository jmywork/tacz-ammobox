import pathlib
import re

NL = chr(10)
p = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\entity\SatelliteGunEntity.java")
t = p.read_text(encoding="utf-8")

# 1.21 builds synced data through a builder
t = t.replace("""    protected void defineSynchedData() {
        this.entityData.define(DATA_GUN, ItemStack.EMPTY);
        this.entityData.define(DATA_INDEX, 0);
        this.entityData.define(DATA_FLASH, 0);
        this.entityData.define(DATA_ROLL, 0.0F);
    }""",
"""    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GUN, ItemStack.EMPTY);
        builder.define(DATA_INDEX, 0);
        builder.define(DATA_FLASH, 0);
        builder.define(DATA_ROLL, 0.0F);
    }""")

# NBT signatures carry the registry lookup now
t = t.replace("protected void readAdditionalSaveData(CompoundTag tag) {",
              "protected void readAdditionalSaveData(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {")
t = t.replace("protected void addAdditionalSaveData(CompoundTag tag) {",
              "protected void addAdditionalSaveData(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {")
t = re.sub(r"(\w+)\.save\(tag\)", r"\1.save(registries, tag)", t)
t = re.sub(r"ItemStack\.of\(([^)]+)\)", r"ItemStack.parseOptional(registries, \1)", t)

p.write_text(t, encoding="utf-8", newline=NL)
print("satellite entity patched")

# renderer fallback id
r = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\client\SatelliteGunRenderer.java")
s = r.read_text(encoding="utf-8")
s = s.replace('ResourceLocation.parse("minecraft", "textures/misc/white.png")',
              'ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png")')
r.write_text(s, encoding="utf-8", newline=NL)
print("satellite renderer patched")

# manager: feature flags are not ported yet
m = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\util\SatelliteRackManager.java")
u = m.read_text(encoding="utf-8")
u = u.replace("import com.taczammobox.config.FeatureFlags;" + NL, "")
u = re.sub(r"FeatureFlags\.\w+\(\)", "true", u)
m.write_text(u, encoding="utf-8", newline=NL)
print("satellite manager patched")
