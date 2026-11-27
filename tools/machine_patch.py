"""Generic patches for porting a 1.20.1 BaseEntityBlock machine to 1.21.1."""
import pathlib
import re

NL = chr(10)


def add_codec(text, cls):
    if "codec()" in text:
        return text
    text = text.replace(
        f"public class {cls} extends BaseEntityBlock {{",
        f"public class {cls} extends BaseEntityBlock {{{NL}"
        f"    public static final com.mojang.serialization.MapCodec<{cls}> CODEC = simpleCodec({cls}::new);")
    text = re.sub(
        r"(@Override\s*\n\s*protected void createBlockStateDefinition)",
        "    @Override\n    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {\n"
        "        return CODEC;\n    }\n\n\\1",
        text, count=1)
    return text


def fix_ticker(text, be_cls):
    pattern = re.compile(r"return createTickerHelper\(type,[^;]+?\)\s*;", re.S)
    return pattern.sub(
        "return (lvl, p, st, be) -> {\n"
        f"            if (be instanceof {be_cls} machine) {{\n"
        f"                {be_cls}.serverTick(lvl, p, st, machine);\n"
        "            }\n        };", text)


def fix_use(text, menu_cls, be_cls, title_key):
    pattern = re.compile(
        r"public InteractionResult use\(BlockState state, Level level, BlockPos pos, Player player,"
        r"\s*InteractionHand hand, BlockHitResult hit\)\s*\{.*?\n    \}", re.S)
    replacement = f'''protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {{
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof {be_cls} machine) {{
            serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, p) -> new {menu_cls}(id, inventory, machine),
                    net.minecraft.network.chat.Component.translatable("{title_key}")), pos);
        }}
        return InteractionResult.sidedSuccess(level.isClientSide);
    }}'''
    return pattern.sub(replacement, text, count=1)


def fix_nbt(text):
    text = text.replace("public void load(CompoundTag tag) {",
                        "public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {")
    text = text.replace("super.load(tag);", "super.loadAdditional(tag, registries);")
    text = text.replace("protected void saveAdditional(CompoundTag tag) {",
                        "protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {")
    text = text.replace("super.saveAdditional(tag);", "super.saveAdditional(tag, registries);")
    text = re.sub(r"\.serializeNBT\(\)", ".serializeNBT(registries)", text)
    text = re.sub(r"\.deserializeNBT\(([^)]+)\)", r".deserializeNBT(registries, \1)", text)
    text = text.replace("ItemStack.isSameItemSameTags(", "ItemStack.isSameItemSameComponents(")
    return text


def fix_capability_calls(text):
    pattern = re.compile(
        r"([\w.]+)\.getCapability\(ForgeCapabilities\.ITEM_HANDLER,\s*([^;]+?)\)\.ifPresent\(\s*(\w+)\s*->\s*\{(.*?)\}\);",
        re.S)
    def repl(m):
        be, side, name, body = m.groups()
        return (f"net.neoforged.neoforge.items.IItemHandler {name} = this.level == null ? null\n"
                f"                    : this.level.getCapability("
                f"net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,\n"
                f"                            {be}.getBlockPos(), {side});\n"
                f"            if ({name} != null) {{{body}}}")
    return pattern.sub(repl, text)


def port_machine(root, block_rel, be_rel, menu_cls, be_cls, title_key):
    block = root / block_rel
    t = block.read_text(encoding="utf-8")
    cls = block.stem
    t = add_codec(t, cls)
    t = fix_ticker(t, be_cls)
    t = fix_use(t, menu_cls, be_cls, title_key)
    t = t.replace("import net.neoforged.neoforge.network.NetworkHooks;", "")
    block.write_text(t, encoding="utf-8", newline=NL)

    be = root / be_rel
    b = be.read_text(encoding="utf-8")
    b = fix_nbt(b)
    b = fix_capability_calls(b)
    be.write_text(b, encoding="utf-8", newline=NL)
    print("patched", block.name, be.name)
