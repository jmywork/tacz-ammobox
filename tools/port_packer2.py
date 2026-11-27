import pathlib

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- ModItems helpers
p = main / "registry" / "ModItems.java"
t = p.read_text(encoding="utf-8")
if "public static Item box(" not in t:
    t = t.replace("""    private ModItems() {
    }""", """    /** The box item for an ammo type, or null when that ammo has no packaged form. */
    public static net.minecraft.world.item.Item box(net.minecraft.resources.ResourceLocation ammoId) {
        var holder = AMMO_BOXES.get(ammoId);
        return holder == null ? null : holder.get();
    }

    /** Crates are not ported yet, so this stays null until the crate item returns. */
    public static net.minecraft.world.item.Item crate(net.minecraft.resources.ResourceLocation ammoId) {
        return null;
    }

    private ModItems() {
    }""")
    p.write_text(t, encoding="utf-8", newline=NL)
    print("ModItems helpers added")

# ---------------------------------------------------------------- packer block registration
p = main / "registry" / "ModBlocks.java"
t = p.read_text(encoding="utf-8")
if "PACKER" not in t:
    t = t.replace("""    private ModBlocks() {
    }""", """    public static final DeferredBlock<Block> PACKER = BLOCKS.register("ammo_packer",
            () -> new com.taczammobox.block.AmmoPackerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)));

    private ModBlocks() {
    }""")
    p.write_text(t, encoding="utf-8", newline=NL)
    print("PACKER block registered")

# ---------------------------------------------------------------- packer block entity + item + menu
p = main / "registry" / "ModBlockEntities.java"
t = p.read_text(encoding="utf-8")
if "PACKER" not in t:
    t = t.replace("""    private ModBlockEntities() {
    }""", """    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.taczammobox.block.AmmoPackerBlockEntity>> PACKER =
            BLOCK_ENTITIES.register("ammo_packer", () -> BlockEntityType.Builder.of(
                    com.taczammobox.block.AmmoPackerBlockEntity::new, ModBlocks.PACKER.get()).build(null));

    private ModBlockEntities() {
    }""")
    p.write_text(t, encoding="utf-8", newline=NL)
    print("PACKER block entity registered")
