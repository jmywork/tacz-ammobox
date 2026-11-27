import pathlib
import re

NL = chr(10)
p = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\item\AmmoBeltItem.java")
t = p.read_text(encoding="utf-8")

# 1.21 tooltip signature
t = t.replace(
    "public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {",
    "public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip," + NL +
    "                                TooltipFlag flag) {")
t = t.replace("@Nullable ", "")
t = t.replace("import javax.annotation.Nullable;" + NL, "")

p.write_text(t, encoding="utf-8", newline=NL)
print("belt tooltip signature fixed")
