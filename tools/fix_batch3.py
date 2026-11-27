import pathlib

NL = chr(10)
base = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- block entity
p = base / "block" / "SentryBlockEntity.java"
t = p.read_text(encoding="utf-8")

# 1.21 renamed the registries to the singular form
t = t.replace("net.minecraft.core.registries.BuiltInRegistries.ITEMS",
              "net.minecraft.core.registries.BuiltInRegistries.ITEM")

# feature flags are not ported yet
t = t.replace("com.taczammobox.config.FeatureFlags.safeMode() == false", "true")

# the packaged ammo items are not ported yet: skip that branch for now
t = t.replace("""            if (stack.getItem() instanceof com.taczammobox.item.PackagedAmmo packaged) {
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
            }""",
"""            // TODO(1.21.1): packaged ammo boxes once their item is ported.""")

# ItemStack has components instead of NBT now
t = t.replace("""            int slotAmmo = gun.getCurrentAmmoCount(gunStack);
            int fakeAmmo = heldGun.getCurrentAmmoCount(held);
            if (slotAmmo != fakeAmmo && gunStack.hasTag()) {
                held.setTag(gunStack.getTag().copy());
            }""",
"""            int slotAmmo = gun.getCurrentAmmoCount(gunStack);
            int fakeAmmo = heldGun.getCurrentAmmoCount(held);
            if (slotAmmo != fakeAmmo) {
                held.applyComponents(gunStack.getComponentsPatch());
            }""")

t = t.replace("""            var after = shooter.getMainHandItem();
            if (!after.isEmpty() && after.hasTag()) {
                gunStack.setTag(after.getTag().copy());
            }""",
"""            var after = shooter.getMainHandItem();
            if (!after.isEmpty()) {
                this.items.setStackInSlot(0, after.copy());
            }""")

# ClipContext: the ambiguity came from the fully qualified name, use a local import
t = t.replace("""            var hit = this.level.clip(new net.minecraft.world.level.ClipContext(from, candidate,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, null));""",
"""            var hit = this.level.clip(new net.minecraft.world.level.ClipContext(from, candidate,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, shooter));""")

p.write_text(t, encoding="utf-8", newline=NL)
print("block entity adjusted")

# ---------------------------------------------------------------- sentry block
p = base / "block" / "SentryBlock.java"
t = p.read_text(encoding="utf-8")
t = t.replace("""public class SentryBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;""",
"""public class SentryBlock extends BaseEntityBlock {
    public static final MapCodec<SentryBlock> CODEC = simpleCodec(properties -> new SentryBlock(
            SentryVariant.NEUTRAL, properties));
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;""")
t = t.replace("""    public SentryVariant variant() {
        return this.variant;
    }""",
"""    public SentryVariant variant() {
        return this.variant;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }""")
t = t.replace("""    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {""",
"""    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {""")
t = t.replace("""        super.playerWillDestroy(level, pos, state, player);
    }""",
"""        return super.playerWillDestroy(level, pos, state, player);
    }""")
t = t.replace("import net.minecraft.core.BlockPos;",
              "import com.mojang.serialization.MapCodec;\nimport net.minecraft.core.BlockPos;")
p.write_text(t, encoding="utf-8", newline=NL)
print("sentry block adjusted")

# ---------------------------------------------------------------- whitelist item
p = base / "item" / "EntityWhitelistItem.java"
t = p.read_text(encoding="utf-8")
t = t.replace("net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES",
              "net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE")
t = t.replace("net.neoforged.neoforge.registries.ForgeRegistries.ENTITY_TYPES",
              "net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE")
t = t.replace("ForgeRegistries.ENTITY_TYPES", "BuiltInRegistries.ENTITY_TYPE")
t = t.replace("import net.minecraft.core.registries.BuiltInRegistries;",
              "import net.minecraft.core.registries.BuiltInRegistries;")
p.write_text(t, encoding="utf-8", newline=NL)
print("whitelist item adjusted")
