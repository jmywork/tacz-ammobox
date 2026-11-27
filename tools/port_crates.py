import pathlib

NL = chr(10)
main = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- CrateBlock codec
p = main / "block" / "CrateBlock.java"
t = p.read_text(encoding="utf-8")
if "codec()" not in t:
    t = t.replace('    public static final com.mojang.serialization.MapCodec<CrateBlock> CODEC = simpleCodec(CrateBlock::new);' + NL, "")
    t = t.replace('public class CrateBlock extends Block {',
                  'public class CrateBlock extends Block {' + NL +
                  '    private final com.mojang.serialization.MapCodec<CrateBlock> codec ='
                  + NL + '            com.mojang.serialization.MapCodec.unit(this);')
    marker = "    @Override" + NL + "    protected void createBlockStateDefinition"
    if marker in t:
        t = t.replace(marker, "    @Override" + NL +
                      "    protected com.mojang.serialization.MapCodec<? extends Block> codec() {" + NL +
                      "        return this.codec;" + NL +
                      "    }" + NL + NL + marker, 1)
    else:
        t = t.replace("    @Override" + NL + "    public ItemStack getCloneItemStack",
                      "    @Override" + NL +
                      "    protected com.mojang.serialization.MapCodec<? extends Block> codec() {" + NL +
                      "        return this.codec;" + NL + "    }" + NL + NL +
                      "    @Override" + NL + "    public ItemStack getCloneItemStack", 1)
    p.write_text(t, encoding="utf-8", newline=NL)
    print("CrateBlock codec fixed")

# ---------------------------------------------------------------- DynamicCrateBlock signatures
p = main / "block" / "DynamicCrateBlock.java"
t = p.read_text(encoding="utf-8")
t = t.replace("""    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }""",
"""    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }""")
t = t.replace("""    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {""",
"""    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {""")
t = t.replace("""        super.playerDestroy(level, player, pos, state, blockEntity, tool);""",
"""        return super.playerWillDestroy(level, pos, state, player);""")
t = t.replace("""            ItemStack crate = crateItem(blockEntity);""",
"""            ItemStack crate = crateItem(level.getBlockEntity(pos));""")
p.write_text(t, encoding="utf-8", newline=NL)
print("DynamicCrateBlock patched")

# ---------------------------------------------------------------- pile BE self-call
p = main / "block" / "AmmoBoxPileBlockEntity.java"
t = p.read_text(encoding="utf-8")
t = t.replace("        saveAdditional(tag);", "        saveAdditional(tag, registries);")
p.write_text(t, encoding="utf-8", newline=NL)
print("pile BE patched")
