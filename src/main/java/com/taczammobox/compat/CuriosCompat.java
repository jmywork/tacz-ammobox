package com.taczammobox.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;
import java.util.function.Predicate;

/**
 * Soft Curios bridge.
 *
 * <p>Curios is imported directly (it is an optional dependency the build compiles against),
 * so every entry point checks that the mod is loaded before touching the API and swallows
 * failures: a missing or changed Curios must never take the server down with an
 * {@code Error} that {@code catch (Exception)} would miss.</p>
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    /** First equipped curio matching the filter, or an empty stack. */
    public static ItemStack findCurio(Player player, Predicate<ItemStack> filter) {
        if (!ModList.get().isLoaded("curios")) {
            return ItemStack.EMPTY;
        }
        ItemStack[] found = {ItemStack.EMPTY};
        try {
            CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
                IItemHandler equipped = curios.getEquippedCurios();
                if (equipped == null) {
                    return;
                }
                for (int i = 0; i < equipped.getSlots(); i++) {
                    ItemStack stack = equipped.getStackInSlot(i);
                    if (!stack.isEmpty() && filter.test(stack)) {
                        found[0] = stack;
                        return;
                    }
                }
            });
        } catch (Throwable ignored) {
            // A Curios version mismatch must only disable the curio lookups.
        }
        return found[0];
    }

    public static void addEquipped(Player player, List<IItemHandler> handlers) {
        if (!ModList.get().isLoaded("curios")) {
            return;
        }
        try {
            CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
                IItemHandler equipped = curios.getEquippedCurios();
                if (equipped != null) {
                    handlers.add(equipped);
                }
            });
        } catch (Throwable ignored) {
            // Same as above: never let a Curios failure escape into gameplay code.
        }
    }
}
