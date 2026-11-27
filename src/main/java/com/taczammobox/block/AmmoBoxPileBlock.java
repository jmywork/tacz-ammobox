package com.taczammobox.block;

import com.taczammobox.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import javax.annotation.Nullable;

/**
 * A small stack of packaged ammo boxes inside one block space. Six boxes are
 * arranged in two columns and three layers; the pallet base is part of the
 * static model and the boxes themselves are drawn by a block entity renderer
 * so each ammo type keeps its own label.
 */
public class AmmoBoxPileBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<AmmoBoxPileBlock> CODEC = simpleCodec(AmmoBoxPileBlock::new);
    public static final int MAX_BOXES = 12;
    public static final IntegerProperty BOXES = IntegerProperty.create("boxes", 1, MAX_BOXES);
    /** Horizontal direction the pile faces, set from the placing player. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape[] SHAPES = new VoxelShape[MAX_BOXES + 1];

    static {
        for (int i = 1; i <= MAX_BOXES; i++) {
            int layers = (i + 5) / 6;
            SHAPES[i] = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D + layers * 6.0D, 16.0D);
        }
    }

    public AmmoBoxPileBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BOXES, 1).setValue(FACING, Direction.NORTH));
    }

        @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

@Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BOXES, FACING);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                               BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BOXES)];
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AmmoBoxPileBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        withdraw(level, pos, state, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        return InteractionResult.sidedSuccess(false);
    }

    /** Takes one box from the pile, or leaves the pile untouched if the player has no room. */
    public static void withdraw(Level level, BlockPos pos, BlockState state, Player player,
                                net.minecraft.world.InteractionHand hand) {
        if (level.isClientSide
                || !(level.getBlockEntity(pos) instanceof AmmoBoxPileBlockEntity pile)
                || pile.getAmmoId() == null) {
            return;
        }
        Item box = ModItems.box(pile.getAmmoId());
        if (box == null) {
            return;
        }
        ItemStack one = new ItemStack(box);
        ItemStack held = player.getItemInHand(hand);
        boolean stored;
        if (held.isEmpty()) {
            player.setItemInHand(hand, one);
            stored = true;
        } else if (held.is(one.getItem()) && held.getCount() < held.getMaxStackSize()) {
            held.grow(1);
            stored = true;
        } else {
            stored = storeInInventory(player, one);
        }
        if (!stored) {
            return;
        }

        int count = state.getValue(BOXES);
        if (count <= 1) {
            level.removeBlock(pos, false);
        } else {
            level.setBlock(pos, state.setValue(BOXES, count - 1), 3);
        }
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP,
                SoundSource.BLOCKS, 0.6F, 1.0F);
    }

    private static boolean storeInInventory(Player player, ItemStack one) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(one.getItem())
                    && stack.getCount() < stack.getMaxStackSize()) {
                stack.grow(1);
                inventory.setChanged();
                return true;
            }
        }
        for (int i = 0; i < 36; i++) {
            if (inventory.getItem(i).isEmpty()) {
                inventory.setItem(i, one);
                inventory.setChanged();
                return true;
            }
        }
        return false;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        dropPile(level, pos, state, blockEntity);
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        dropPile(level, pos, state, level.getBlockEntity(pos));
        super.onBlockExploded(state, level, pos, explosion);
    }

    private static void dropPile(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        if (level.isClientSide || !(blockEntity instanceof AmmoBoxPileBlockEntity pile)
                || pile.getAmmoId() == null) {
            return;
        }
        Item box = ModItems.box(pile.getAmmoId());
        if (box == null) {
            return;
        }
        ItemStack stack = new ItemStack(box, state.getValue(BOXES));
        if (!stack.isEmpty()) {
            Block.popResource(level, pos, stack);
        }
    }
}
