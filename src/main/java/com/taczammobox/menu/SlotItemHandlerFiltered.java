package com.taczammobox.menu;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.function.Predicate;

/** Slot that only accepts stacks matching a predicate. */
public class SlotItemHandlerFiltered extends SlotItemHandler {
    private final Predicate<ItemStack> filter;

    public SlotItemHandlerFiltered(IItemHandler handler, int index, int x, int y, Predicate<ItemStack> filter) {
        super(handler, index, x, y);
        this.filter = filter;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return this.filter.test(stack) && super.mayPlace(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
