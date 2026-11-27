import pathlib
import re

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- crate BE update tag
p = main / "block" / "DynamicCrateBlockEntity.java"
t = p.read_text(encoding="utf-8")
t = t.replace("public CompoundTag getUpdateTag() {",
              "public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {")
p.write_text(t, encoding="utf-8", newline=NL)
print("crate update tag patched")

# ---------------------------------------------------------------- crate renderer vertex builder
p = main / "client" / "DynamicCrateRenderer.java"
t = p.read_text(encoding="utf-8")
pattern = re.compile(
    r"consumer\.vertex\(([^,]+),\s*([^,]+),\s*([^,]+),\s*([^)]+)\)\.color\((\d+),\s*(\d+),\s*(\d+),\s*(\d+)\)"
    r"\.uv\(([^,]+),\s*([^)]+)\)\.overlayCoords\(([^)]+)\)\.uv2\(([^)]+)\)\.normal\(([^,]+),\s*([^,]+),\s*([^)]+)\)\.endVertex\(\);")
def repl(m):
    matrix, x, y, z, r, g, b, a, u, v, ov, light, nx, ny, nz = m.groups()
    return (f"consumer.addVertex({matrix}, {x}, {y}, {z}).setColor({r}, {g}, {b}, {a})"
            f".setUv({u}, {v}).setOverlay({ov}).setLight({light})"
            f".setNormal({nx}, {ny}, {nz});")
t, n = pattern.subn(repl, t)
p.write_text(t, encoding="utf-8", newline=NL)
print("crate renderer vertices updated:", n)

# any leftover vertex(...) chains
t = p.read_text(encoding="utf-8")
if ".vertex(" in t:
    print("WARNING: leftover .vertex( chains remain")
