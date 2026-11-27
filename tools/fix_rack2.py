import pathlib
import re

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- menu: back to plain setTag
p = base / "menu" / "SatelliteRackMenu.java"
t = p.read_text(encoding="utf-8")
t = t.replace("com.taczammobox.util.ItemData.setTag(this.rack, withGuns(this.rack, empty));",
              "com.taczammobox.util.ItemData.put(this.rack, TAG_GUNS, empty);")
p.write_text(t, encoding="utf-8", newline=NL)
print("menu write fixed")

# ---------------------------------------------------------------- item: stack lists use registry access
p = base / "item" / "SatelliteRackItem.java"
t = p.read_text(encoding="utf-8")
t = t.replace("out.set(i, ItemStack.of(list.getCompound(i)));",
              "out.set(i, ItemStack.parseOptional(level.registryAccess(), list.getCompound(i)));")
t = t.replace("list.add(stack.save(new CompoundTag()));",
              "list.add(stack.save(level.registryAccess(), new CompoundTag()));")
t = t.replace("public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {",
              "public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip," + NL +
              "                                TooltipFlag flag) {")
t = t.replace("@Nullable ", "")
p.write_text(t, encoding="utf-8", newline=NL)
print("rack item fixed")

# ---------------------------------------------------------------- manager: player tick event
p = base / "util" / "SatelliteRackManager.java"
t = p.read_text(encoding="utf-8")
t = t.replace("public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent event) {",
              "public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {")
t = t.replace("if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {",
              "if (event.getEntity().level().isClientSide()) {")
t = t.replace("event.player", "event.getEntity()")
p.write_text(t, encoding="utf-8", newline=NL)
print("manager tick fixed")
