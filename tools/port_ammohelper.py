import pathlib

NL = chr(10)
p = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\util\AmmoBoxHelper.java")

p.write_text('''package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;

/**
 * Ammo packaging helpers.
 *
 * <p>Only the pieces the sentry needs are ported so far: the 1.20.1 file also packed and
 * unpacked boxes through item NBT, which has to be reworked on top of data components
 * before the box items come back.</p>
 */
public final class AmmoBoxHelper {
    public static final int BOXES_PER_CRATE = 9;
    private static final int FALLBACK_ROUNDS = 60;

    private AmmoBoxHelper() {
    }

    /**
     * One box holds exactly one stack of the ammo type, using TACZ's own
     * {@code stack_size} (gun packs are free to change it per ammo).
     */
    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }
}
''', encoding="utf-8", newline=NL)
print("AmmoBoxHelper subset written")

# re-enable the packaged-ammo branch in the sentry (only when the box item exists)
be = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\block\SentryBlockEntity.java")
t = be.read_text(encoding="utf-8")
old = "            // TODO(1.21.1): packaged ammo boxes once their item is ported."
new = '''            if (stack.getItem() instanceof com.taczammobox.item.PackagedAmmo packaged) {
                if (!packaged.getType().ammoId().equals(ammoId)) {
                    continue;
                }
                int rounds = com.taczammobox.util.AmmoBoxHelper.roundsPerBox(packaged.getType())
                        * packaged.boxesPerItem();
                int use = Math.min(need, rounds);
                stack.shrink(1);
                taken += use;
                setChanged();
                continue;
            }'''
if old in t:
    t = t.replace(old, new, 1)
    be.write_text(t, encoding="utf-8", newline=NL)
    print("sentry packaged ammo branch restored")
else:
    print("sentry branch pattern missing")
