package com.taczammobox.item;

import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.taczammobox.AmmoType;
import com.taczammobox.util.AmmoBoxHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * One box of packaged ammo. Right-click unpacks it into loose TACZ rounds.
 *
 * <p>The 1.20.1 version also stacked boxes into piles and unpacked crates; those pieces
 * return together with the pile block once its block entity is ported.</p>
 */
public class AmmoBoxItem extends Item implements PackagedAmmo {
    private final AmmoType type;

    public AmmoBoxItem(AmmoType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public AmmoType getType() {
        return this.type;
    }

    @Override
    public int boxesPerItem() {
        return 1;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.taczammobox.box", this.type.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.taczammobox.box.rounds",
                AmmoBoxHelper.roundsPerBox(this.type)).withStyle(ChatFormatting.GRAY));
    }


    /**
     * Sneak + right click places a box pile; a plain right click falls through to the
     * unpack action in {@link #use}.
     */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        var level = context.getLevel();
        var clickedPos = context.getClickedPos();
        var clicked = level.getBlockState(clickedPos);
        var held = context.getItemInHand();

        // stacking onto an existing pile of the same ammo
        if (clicked.getBlock() instanceof com.taczammobox.block.AmmoBoxPileBlock
                && level.getBlockEntity(clickedPos) instanceof com.taczammobox.block.AmmoBoxPileBlockEntity pile
                && this.type.ammoId().equals(pile.getAmmoId())) {
            int boxes = clicked.getValue(com.taczammobox.block.AmmoBoxPileBlock.BOXES);
            if (boxes >= com.taczammobox.block.AmmoBoxPileBlock.MAX_BOXES) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                level.setBlock(clickedPos,
                        clicked.setValue(com.taczammobox.block.AmmoBoxPileBlock.BOXES, boxes + 1), 3);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }

        var placePos = clickedPos.relative(context.getClickedFace());
        if (!level.getBlockState(placePos).canBeReplaced()
                || !level.mayInteract(player, placePos)
                || !player.mayUseItemAt(placePos, context.getClickedFace(), held)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            var pileState = com.taczammobox.registry.ModBlocks.BOX_PILE.get().defaultBlockState()
                    .setValue(com.taczammobox.block.AmmoBoxPileBlock.FACING,
                            player.getDirection().getOpposite());
            level.setBlock(placePos, pileState, 3);
            if (level.getBlockEntity(placePos) instanceof com.taczammobox.block.AmmoBoxPileBlockEntity pile) {
                pile.setAmmoId(this.type.ammoId());
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        ItemStack rounds = AmmoItemBuilder.create()
                .setId(this.type.ammoId())
                .setCount(AmmoBoxHelper.roundsPerBox(this.type))
                .build();
        if (!player.getInventory().add(rounds)) {
            player.drop(rounds, false);
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        return InteractionResultHolder.success(stack);
    }
}
