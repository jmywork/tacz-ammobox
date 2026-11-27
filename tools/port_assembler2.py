import pathlib
import re

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- recipes: correct holder class
p = main / "util" / "AssemblerRecipes.java"
t = p.read_text(encoding="utf-8")
t = t.replace("com.tacz.guns.crafting.ModRecipe.GUN_SMITH_TABLE_CRAFTING.get()",
              "com.tacz.guns.init.ModRecipe.GUN_SMITH_TABLE_CRAFTING.get()")
p.write_text(t, encoding="utf-8", newline=NL)
print("recipe holder fixed")

# ---------------------------------------------------------------- assembler BE capability calls
p = main / "block" / "AmmoAssemblerBlockEntity.java"
t = p.read_text(encoding="utf-8")
old = """            neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                    .ifPresent(source -> pullFrom(source, inputs, entry));"""
new = """            net.neoforged.neoforge.items.IItemHandler source = this.level.getCapability(
                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    neighbour.getBlockPos(), direction.getOpposite());
            if (source != null) {
                pullFrom(source, inputs, entry);
            }"""
t = t.replace(old, new)

old2 = re.compile(
    r"            neighbour\.getCapability\(ForgeCapabilities\.ITEM_HANDLER, direction\.getOpposite\(\)\)\s*"
    r"\.ifPresent\(target -> \{(.*?)\}\);\s*", re.S)
def repl(m):
    body = m.group(1)
    return ("            net.neoforged.neoforge.items.IItemHandler target = this.level.getCapability(\n"
            "                    net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,\n"
            "                    neighbour.getBlockPos(), direction.getOpposite());\n"
            "            if (target != null) {" + body + "            }\n")
t = old2.sub(repl, t, count=1)
p.write_text(t, encoding="utf-8", newline=NL)
print("assembler capability calls rewritten")

# ---------------------------------------------------------------- screen: scroll signature
p = main / "client" / "AmmoAssemblerScreen.java"
t = p.read_text(encoding="utf-8")
t = t.replace("return super.mouseScrolled(mouseX, mouseY, delta);",
              "return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);")
t = t.replace("public boolean mouseScrolled(double mouseX, double mouseY, double delta) {",
              "public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {")
p.write_text(t, encoding="utf-8", newline=NL)
print("screen patched")
