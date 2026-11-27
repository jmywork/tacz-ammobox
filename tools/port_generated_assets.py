import pathlib
import re

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
main = base / "src" / "main" / "java" / "com" / "taczammobox"
pend = base / "src" / "pending" / "java" / "com" / "taczammobox"

# bring the generator back and adapt it to the 1.21 pack API
src = pend / "client" / "GeneratedAssets.java"
t = src.read_text(encoding="utf-8")

old = re.compile(r"            Pack pack = Pack\.readMetaAndCreate\(.*?\);\n", re.S)
new = '''            PackLocationInfo location = new PackLocationInfo(
                    PACK_ID,
                    Component.literal("TACZ Ammo Box generated assets"),
                    PackSource.BUILT_IN,
                    java.util.Optional.empty());
            Pack pack = Pack.readMetaAndCreate(
                    location,
                    new PathPackResources.PathResourcesSupplier(root),
                    PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(true, Pack.Position.TOP, true));
'''
t2, n = old.subn(new, t)

# imports the new code needs
extra = (NL + "import net.minecraft.server.packs.PackLocationInfo;" + NL +
         "import net.minecraft.server.packs.PackSelectionConfig;" + NL +
         "import net.minecraft.server.packs.PackType;" + NL +
         "import net.minecraft.server.packs.PathPackResources;" + NL +
         "import net.minecraft.server.packs.repository.Pack;" + NL +
         "import net.minecraft.server.packs.repository.PackSource;" + NL)
if "import net.minecraft.server.packs.PackLocationInfo;" not in t2:
    t2 = t2.replace("import net.minecraft.server.packs.PackType;", extra.strip() + NL + "import net.minecraft.server.packs.PackType;", 1)

(main / "client" / "GeneratedAssets.java").parent.mkdir(parents=True, exist_ok=True)
(main / "client" / "GeneratedAssets.java").write_text(t2, encoding="utf-8", newline=NL)
print("generator adapted, substitutions:", n)
