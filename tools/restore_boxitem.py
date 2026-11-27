import pathlib

NL = chr(10)
p = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\item\AmmoBoxItem.java")

p.write_text('''package com.taczammobox.item;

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
''', encoding="utf-8", newline=NL)
print("AmmoBoxItem simplified again")

# the ammo helper subset has to come back too
helper = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox\util\AmmoBoxHelper.java")
helper.write_text('''package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;

/** Ammo packaging helpers (sentry-facing subset). */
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
print("AmmoBoxHelper restored")
