import pathlib
import re

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- satellite entity
p = main / "entity" / "SatelliteGunEntity.java"
t = p.read_text(encoding="utf-8")
t = t.replace("tag.put(\"Gun\", this.getGun().save(new CompoundTag()));",
              "tag.put(\"Gun\", this.getGun().save(registries, new CompoundTag()));")
t = t.replace("""    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
""", "")
p.write_text(t, encoding="utf-8", newline=NL)
print("satellite entity fixed")

# ---------------------------------------------------------------- rack screen
p = main / "client" / "SatelliteRackScreen.java"
t = p.read_text(encoding="utf-8")
t = t.replace("this.renderBackground(graphics);", "super.renderBackground(graphics, mouseX, mouseY, partialTick);")
p.write_text(t, encoding="utf-8", newline=NL)
print("rack screen fixed")

# ---------------------------------------------------------------- menu registration
p = main / "registry" / "ModMenus.java"
t = p.read_text(encoding="utf-8")
q = chr(34)
if "SATELLITE_RACK" not in t:
    t = t.replace("    private ModMenus() {",
'''    public static final DeferredHolder<MenuType<?>, MenuType<com.taczammobox.menu.SatelliteRackMenu>> SATELLITE_RACK =
            MENUS.register(''' + q + '''satellite_rack''' + q + ''', () -> IMenuTypeExtension.create(
                    (id, inventory, buffer) -> new com.taczammobox.menu.SatelliteRackMenu(id, inventory)));

    private ModMenus() {''')
    p.write_text(t, encoding="utf-8", newline=NL)
    print("satellite rack menu registered")
