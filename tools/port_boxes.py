import pathlib

NL = chr(10)
java = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1\src\main\java\com\taczammobox")

# ---------------------------------------------------------------- ammo box item (simplified)
(java / "item" / "AmmoBoxItem.java").write_text('''package com.taczammobox.item;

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
print("AmmoBoxItem written")

# ---------------------------------------------------------------- register the boxes
reg = java / "registry" / "ModItems.java"
t = reg.read_text(encoding="utf-8")
t = t.replace('''    private ModItems() {
    }''', '''    /** One box item per ammo type declared in {@link AmmoTypes}. */
    public static final java.util.Map<net.minecraft.resources.ResourceLocation,
            net.neoforged.neoforge.registries.DeferredItem<?>> AMMO_BOXES = new java.util.LinkedHashMap<>();

    static {
        for (com.taczammobox.AmmoType type : AmmoTypes.all()) {
            String name = type.itemName() + "_box";
            AMMO_BOXES.put(type.ammoId(), ITEMS.register(name,
                    () -> new com.taczammobox.item.AmmoBoxItem(type, new net.minecraft.world.item.Item.Properties())));
        }
    }

    private ModItems() {
    }''')
reg.write_text(t, encoding="utf-8", newline=NL)
print("box items registered")

# creative tab lists the boxes too
tab = java / "registry" / "ModCreativeTabs.java"
c = tab.read_text(encoding="utf-8")
c = c.replace('''                        output.accept(ModItems.SENTRY_HOSTILE.get());''',
'''                        output.accept(ModItems.SENTRY_HOSTILE.get());
                        ModItems.AMMO_BOXES.values().forEach(item -> output.accept(item.get()));''')
tab.write_text(c, encoding="utf-8", newline=NL)
print("creative tab updated")

# main class: load the ammo type table before item registration
main = java / "TaczAmmoBoxMod.java"
m = main.read_text(encoding="utf-8")
m = m.replace("        ModBlocks.register(modBus);",
              "        com.taczammobox.registry.AmmoTypes.init();\n        ModBlocks.register(modBus);")
main.write_text(m, encoding="utf-8", newline=NL)
print("main class initialises the ammo types")
