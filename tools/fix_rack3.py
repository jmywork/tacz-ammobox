import pathlib

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- rack item: no level in scope
p = base / "item" / "SatelliteRackItem.java"
t = p.read_text(encoding="utf-8")
t = t.replace("out.set(i, ItemStack.parseOptional(level.registryAccess(), list.getCompound(i)));",
              "out.set(i, ItemStack.parseOptional(net.minecraft.core.RegistryAccess.EMPTY, list.getCompound(i)));")
t = t.replace("list.add(stack.save(level.registryAccess(), new CompoundTag()));",
              "list.add(stack.save(net.minecraft.core.RegistryAccess.EMPTY, new CompoundTag()));")
p.write_text(t, encoding="utf-8", newline=NL)
print("rack item registry access fixed")

# ---------------------------------------------------------------- manager: entity type + curios
p = base / "util" / "SatelliteRackManager.java"
t = p.read_text(encoding="utf-8")
t = t.replace("ModEntities.SATELLITE_GUN.get()", "ModEntities.SATELLITE_GUN.get()")
t = t.replace("ItemStack found = CuriosCompat.findCurio(player, stack -> stack.getItem() instanceof SatelliteRackItem);",
              "ItemStack found = ItemStack.EMPTY;")
p.write_text(t, encoding="utf-8", newline=NL)
print("manager curios lookup stubbed")

# ---------------------------------------------------------------- register the entity + item + screen
reg = base / "registry" / "ModEntities.java"
t = reg.read_text(encoding="utf-8")
if "SATELLITE_GUN" not in t:
    t = t.replace("    private ModEntities() {",
'''    public static final DeferredHolder<EntityType<?>, EntityType<com.taczammobox.entity.SatelliteGunEntity>> SATELLITE_GUN =
            ENTITIES.register("satellite_gun", () -> EntityType.Builder
                    .<com.taczammobox.entity.SatelliteGunEntity>of(
                            com.taczammobox.entity.SatelliteGunEntity::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(TaczAmmoBoxMod.MOD_ID + ":satellite_gun"));

    private ModEntities() {''')
    reg.write_text(t, encoding="utf-8", newline=NL)
    print("satellite entity registered")

items = base / "registry" / "ModItems.java"
t = items.read_text(encoding="utf-8")
if "SATELLITE_RACK" not in t:
    t = t.replace("    private ModItems() {",
'''    public static final DeferredItem<?> SATELLITE_RACK = ITEMS.register("satellite_rack",
            () -> new com.taczammobox.item.SatelliteRackItem(
                    new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    private ModItems() {''')
    items.write_text(t, encoding="utf-8", newline=NL)
    print("satellite rack item registered")

tab = base / "registry" / "ModCreativeTabs.java"
t = tab.read_text(encoding="utf-8")
if "SATELLITE_RACK" not in t:
    t = t.replace("ModItems.AMMO_BOXES.values()", "output.accept(ModItems.SATELLITE_RACK.get());\n                        ModItems.AMMO_BOXES.values()")
    tab.write_text(t, encoding="utf-8", newline=NL)

setup = base / "client" / "ClientSetup.java"
t = setup.read_text(encoding="utf-8")
if "SATELLITE_GUN" not in t:
    t = t.replace("        event.registerEntityRenderer(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorRenderer::new);",
                  "        event.registerEntityRenderer(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorRenderer::new);\n"
                  "        event.registerEntityRenderer(ModEntities.SATELLITE_GUN.get(),\n"
                  "                com.taczammobox.client.SatelliteGunRenderer::new);")
    t = t.replace("        event.register(ModMenus.ASSEMBLER.get(), com.taczammobox.client.AmmoAssemblerScreen::new);",
                  "        event.register(ModMenus.ASSEMBLER.get(), com.taczammobox.client.AmmoAssemblerScreen::new);\n"
                  "        event.register(ModMenus.SATELLITE_RACK.get(),\n"
                  "                com.taczammobox.client.SatelliteRackScreen::new);")
    setup.write_text(t, encoding="utf-8", newline=NL)
    print("satellite renderer and screen registered")
