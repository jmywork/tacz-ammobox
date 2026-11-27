import pathlib
import re
import shutil

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
main = wt / "src" / "main" / "java" / "com" / "taczammobox"
pend = wt / "src" / "pending" / "java" / "com" / "taczammobox"

# ---------------------------------------------------------------- park curios/waste dependants
for rel in ("util/AmmoBeltHelper.java", "util/AmmoChainHelper.java",
            "item/AmmoBeltItem.java", "item/AmmoChainItem.java",
            "item/CrateBlockItem.java", "item/DynamicCrateBlockItem.java"):
    p = main / rel
    if p.exists():
        dst = pend / rel
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(p, dst)
        p.unlink()
        print("parked", rel)

# ---------------------------------------------------------------- reduced ammo helper
(main / "util" / "AmmoBoxHelper.java").write_text('''package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;

/**
 * Ammo packaging helpers.
 *
 * <p>Only the pieces the sentry and the packer need are ported so far. The 1.20.1 file also
 * filled boxes from loose rounds across Curios and Sophisticated Backpacks; that part comes
 * back with the container compat layer.</p>
 */
public final class AmmoBoxHelper {
    public static final int BOXES_PER_CRATE = 9;
    private static final int FALLBACK_ROUNDS = 60;

    private AmmoBoxHelper() {
    }

    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }
}
''', encoding="utf-8", newline=NL)
print("reduced AmmoBoxHelper written")

# ---------------------------------------------------------------- packer block fixes
p = main / "block" / "AmmoPackerBlock.java"
t = p.read_text(encoding="utf-8")
t = t.replace("""public class AmmoPackerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;""",
"""public class AmmoPackerBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<AmmoPackerBlock> CODEC =
            simpleCodec(AmmoPackerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;""")
t = t.replace("""    @Override
    public void neighborChanged(""",
"""    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public void neighborChanged(""")
t = t.replace("""        return createTickerHelper(type, com.taczammobox.registry.ModBlockEntities.PACKER.get(),
                AmmoPackerBlockEntity::serverTick);""",
"""        return (lvl, p, st, be) -> {
            if (be instanceof AmmoPackerBlockEntity packer) {
                AmmoPackerBlockEntity.serverTick(lvl, p, st, packer);
            }
        };""")
t = t.replace("""    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof AmmoPackerBlockEntity packer
                    && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                net.neoforged.neoforge.network.NetworkHooks.openScreen(serverPlayer, packer, buffer -> buffer.writeBlockPos(pos));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }""",
"""    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof AmmoPackerBlockEntity packer) {
            serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, p) -> new com.taczammobox.menu.AmmoPackerMenu(id, inventory, packer),
                    net.minecraft.network.chat.Component.translatable("container.taczammobox.ammo_packer")), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }""")
p.write_text(t, encoding="utf-8", newline=NL)
print("packer block patched")

# ---------------------------------------------------------------- capability lookups in the BE
p = main / "block" / "AmmoPackerBlockEntity.java"
t = p.read_text(encoding="utf-8")
old = """            neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).ifPresent(source -> {
                AutoIoHelper.pull(inventory, source);
            });"""
new = """            net.neoforged.neoforge.items.IItemHandler source = this.level == null ? null
                    : this.level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            neighbor.getBlockPos(), direction.getOpposite());
            if (source != null) {
                AutoIoHelper.pull(inventory, source);
            }"""
t = t.replace(old, new)
old2 = """            neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).ifPresent(target -> {
                ItemStack remainder = ItemHandlerHelper.insertItem(target, output.copy(), false);
                inventory.setStackInSlot(SLOT_OUTPUT, remainder);
            });"""
new2 = """            net.neoforged.neoforge.items.IItemHandler target = this.level == null ? null
                    : this.level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                            neighbor.getBlockPos(), direction.getOpposite());
            if (target != null) {
                ItemStack remainder = net.neoforged.neoforge.items.ItemHandlerHelper
                        .insertItem(target, output.copy(), false);
                inventory.setStackInSlot(SLOT_OUTPUT, remainder);
            }"""
t = t.replace(old2, new2)
p.write_text(t, encoding="utf-8", newline=NL)
print("packer block entity patched")
