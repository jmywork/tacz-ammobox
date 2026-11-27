package com.taczammobox.menu;

import com.tacz.guns.api.item.IGun;
import com.taczammobox.block.SentryBlockEntity;
import com.taczammobox.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/**
 * Machine-style panel: one gun slot on its own row, five ammo slots below.
 * There is no player inventory grid; items are dragged with the cursor.
 */
public class SentryMenu extends AbstractContainerMenu {
    public static final int GUN_X = 79;
    public static final int GUN_Y = 14;
    public static final int AMMO_Y = 38;
    public static final int AMMO_X0 = 38;
    public static final int AMMO_STEP = 20;

    private final SentryBlockEntity turret;
    private final BlockPos pos;

    public SentryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public SentryMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModMenus.TURRET.get(), id);
        this.pos = pos;
        this.turret = inventory.player.level().getBlockEntity(pos) instanceof SentryBlockEntity found ? found : null;
        if (this.turret != null) {
            this.addSlot(new SlotItemHandler(this.turret, 0, GUN_X, GUN_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return IGun.getIGunOrNull(stack) != null;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
            for (int i = 0; i < SentryBlockEntity.AMMO_SLOTS; i++) {
                final int index = i + 1;
                this.addSlot(new SlotItemHandler(this.turret, index, AMMO_X0 + i * AMMO_STEP, AMMO_Y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        // Only ammo: loose TACZ rounds or one of our ammo boxes.
                        // Guns belong in the top slot.
                        if (com.tacz.guns.api.item.IAmmo.getIAmmoOrNull(stack) != null
                                || stack.getItem() instanceof com.taczammobox.item.PackagedAmmo) {
                            return true;
                        }
                        // TACZ's own ammo boxes (iron / gold / diamond) implement IAmmoBox.
                        if (stack.getItem() instanceof com.tacz.guns.api.item.IAmmoBox) {
                            return true;
                        }
                        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                        return id.getPath().contains("ammo");
                    }
                });
            }
            // Only the neutral turret uses a whitelist, so only it gets the slot.
            if (this.turret.variant() == com.taczammobox.entity.SentryVariant.NEUTRAL) {
                this.addSlot(new com.taczammobox.menu.SlotItemHandlerFiltered(this.turret,
                        SentryBlockEntity.WHITELIST_SLOT, WHITELIST_X, WHITELIST_Y,
                        stack -> stack.getItem() instanceof com.taczammobox.item.EntityWhitelistItem));
            }
        }
        // Player inventory so items can actually be moved in and out.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 74 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 132));
        }
    }

    /** Slot index of the whitelist item inside the turret inventory. */
    public static final int WHITELIST_INDEX = SentryBlockEntity.WHITELIST_SLOT;
    public static final int WHITELIST_X = 152;
    public static final int WHITELIST_Y = 14;

    /** True when this menu belongs to a neutral turret (the only variant with a whitelist). */
    public boolean hasWhitelistSlot() {
        return this.turret != null && this.turret.variant() == com.taczammobox.entity.SentryVariant.NEUTRAL;
    }

    public SentryBlockEntity turret() {
        return this.turret;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.turret != null
                && this.turret.getLevel() != null
                && !this.turret.isRemoved()
                && player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        // Only turret slots exist, so quick-move just hops between the gun row and the ammo row.
        boolean moved;
        if (index == 0) {
            moved = this.moveItemStackTo(stack, 1, this.slots.size(), false);
        } else {
            moved = this.moveItemStackTo(stack, 0, 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
