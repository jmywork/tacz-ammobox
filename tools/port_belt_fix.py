import pathlib

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# minimal AutoFireTier stand-in until the real class is ported
tier = main / "util" / "AutoFireTier.java"
tier.write_text('''package com.taczammobox.util;

import net.minecraft.world.item.ItemStack;

/**
 * Auto-fire tier table.
 *
 * <p>The 1.20.1 class also rewrote TACZ gun data for the easter-egg magazines. Until that
 * port lands this reports "no tier", which keeps the belt on the gun's stock cadence.</p>
 */
public final class AutoFireTier {
    public static final int TIER_COUNT = 3;

    private AutoFireTier() {
    }

    public static AutoFireTier of(ItemStack gun) {
        return null;
    }

    public boolean isInfinite() {
        return false;
    }

    public int capacity() {
        return 0;
    }
}
''', encoding="utf-8", newline=NL)
print("AutoFireTier stub written")

# chain helper: the stack capability call has no 1.21 equivalent in this path
p = main / "util" / "AmmoChainHelper.java"
t = p.read_text(encoding="utf-8")
old = "            stack.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {"
if old in t:
    t = t.replace(old, "            net.neoforged.neoforge.items.IItemHandler handler = null;" + NL + "            if (handler != null) {")
    p.write_text(t, encoding="utf-8", newline=NL)
    print("chain capability call stubbed")
else:
    print("chain pattern not found")
