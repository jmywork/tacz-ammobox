import pathlib

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- block item
p = base / "item" / "SentryBlockItem.java"
t = p.read_text(encoding="utf-8")
t = t.replace("""    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        com.taczammobox.client.SentryItemClient.init(consumer);
    }
""", "")
t = t.replace("import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;\n", "")
t = t.replace("import java.util.function.Consumer;\n", "")
p.write_text(t, encoding="utf-8", newline=NL)
print("block item trimmed")

# ---------------------------------------------------------------- whitelist item
p = base / "item" / "EntityWhitelistItem.java"
t = p.read_text(encoding="utf-8")

t = t.replace("import net.minecraft.nbt.CompoundTag;",
              "import net.minecraft.core.component.DataComponents;\n"
              "import net.minecraft.nbt.CompoundTag;")
t = t.replace("import net.minecraft.world.item.TooltipFlag;",
              "import net.minecraft.world.item.TooltipFlag;\n"
              "import net.minecraft.world.item.component.CustomData;")
t = t.replace("import javax.annotation.Nullable;\n", "")

t = t.replace("""    public static List<String> entries(ItemStack stack) {
        List<String> out = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG, ListTag.TAG_LIST)) {
            return out;
        }""",
"""    private static CompoundTag tagOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    private static void setTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static List<String> entries(ItemStack stack) {
        List<String> out = new ArrayList<>();
        CompoundTag tag = tagOf(stack);
        if (!tag.contains(TAG, ListTag.TAG_LIST)) {
            return out;
        }""")

t = t.replace('stack.getOrCreateTag().put(TAG, list);', 'CompoundTag tag = tagOf(stack);' + NL +
              '        tag.put(TAG, list);' + NL +
              '        setTag(stack, tag);')
t = t.replace('        stack.getOrCreateTag().put(TAG, list);', '        setTag(stack, tag);')

# 1.21 tooltip signature
t = t.replace("""    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {""",
"""    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {""")
p.write_text(t, encoding="utf-8", newline=NL)
print("whitelist item ported to data components")
