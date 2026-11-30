package com.taczammobox.block;

import com.taczammobox.menu.AmmoAssemblerMenu;
import com.taczammobox.util.AssemblerRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Recipe-driven ammo assembler with no player crafting slots.
 *
 * <p>Automation feeds the nine input slots from the sides marked INPUT; the machine matches
 * the selected gun-smith-table recipe, consumes its ingredients and pushes the result into
 * the three output slots, which are extracted or pushed out of the OUTPUT faces. A lock
 * switch freezes the current ammo/recipe selection.</p>
 */
public class AmmoAssemblerBlockEntity extends BlockEntity implements MenuProvider,
        com.taczammobox.util.FePower.Consumer {
    public static final int INPUT_SLOTS = 9;
    public static final int OUTPUT_SLOTS = 3;
    public static final int SLOTS = INPUT_SLOTS + OUTPUT_SLOTS;

    public enum SideMode {
        INPUT,
        OUTPUT,
        DISABLED
    }

    public enum RedstoneMode {
        IGNORE,
        HIGH,
        LOW
    }

    private int selectedAmmo = -1;
    private int selectedRecipe = -1;
    private int progress;
    /** FE buffer; unused while {@code features.json → energy} is false. */
    private final com.taczammobox.util.EnergyBuffer feBuffer =
            new com.taczammobox.util.EnergyBuffer(com.taczammobox.util.FePower.capacityFor("assembler", true));
    private boolean locked;
    private int pullCooldown;

    private final SideMode[] sides = {SideMode.OUTPUT, SideMode.INPUT, SideMode.INPUT,
            SideMode.INPUT, SideMode.INPUT, SideMode.INPUT};
    private RedstoneMode redstoneMode = RedstoneMode.IGNORE;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler inputView = new RangedWrapper(inventory, 0, INPUT_SLOTS) {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    };

    private final IItemHandler outputView = new RangedWrapper(inventory, INPUT_SLOTS, SLOTS) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }
    };

    /** Internal views for the tick: the side-facing views above restrict access. */
    private final RangedWrapper internalInputs = new RangedWrapper(inventory, 0, INPUT_SLOTS);
    private final RangedWrapper internalOutputs = new RangedWrapper(inventory, INPUT_SLOTS, SLOTS);

    private final LazyOptional<IItemHandler> inputOptional = LazyOptional.of(() -> inputView);
    private final LazyOptional<IItemHandler> outputOptional = LazyOptional.of(() -> outputView);

    /** Some pipes query without a side; expose inputs for insert and outputs for extract. */
    private final IItemHandler combinedView = new IItemHandler() {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < INPUT_SLOTS ? inventory.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= INPUT_SLOTS ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < INPUT_SLOTS && inventory.isItemValid(slot, stack);
        }
    };

    private final LazyOptional<IItemHandler> combinedOptional = LazyOptional.of(() -> combinedView);
    private final boolean[] loggedSides = new boolean[7];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> selectedAmmo;
                case 1 -> selectedRecipe;
                case 2 -> progress;
                case 3 -> locked ? 1 : 0;
                case 4, 5, 6, 7, 8, 9 -> sides[index - 4].ordinal();
                case 10 -> redstoneMode.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> selectedAmmo = value;
                case 1 -> selectedRecipe = value;
                case 2 -> progress = Math.max(0, value);
                case 3 -> locked = value != 0;
                case 4, 5, 6, 7, 8, 9 -> sides[index - 4] =
                        SideMode.values()[Math.floorMod(value, SideMode.values().length)];
                case 10 -> redstoneMode =
                        RedstoneMode.values()[Math.floorMod(value, RedstoneMode.values().length)];
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return 11;
        }
    };

    public AmmoAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(com.taczammobox.registry.ModBlockEntities.ASSEMBLER.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public ContainerData getData() {
        return data;
    }

    public List<AssemblerRecipes.Group> groups() {
        return level == null ? List.of() : AssemblerRecipes.groups(level);
    }

    public boolean isLocked() {
        return locked;
    }

    public void cycleSide(Direction direction) {
        int index = direction.ordinal();
        sides[index] = SideMode.values()[(sides[index].ordinal() + 1) % SideMode.values().length];
        setChanged();
    }

    public void cycleRedstone() {
        redstoneMode = RedstoneMode.values()[(redstoneMode.ordinal() + 1) % RedstoneMode.values().length];
        setChanged();
    }

    public void toggleLock() {
        if (!locked && selectedEntry() == null) {
            return;
        }
        locked = !locked;
        setChanged();
    }

    public void selectAmmo(int index) {
        if (locked) {
            return;
        }
        List<AssemblerRecipes.Group> groups = groups();
        selectedAmmo = index >= 0 && index < groups.size() ? index : -1;
        selectedRecipe = -1;
        progress = 0;
        setChanged();
    }

    public void selectRecipe(int index) {
        if (locked) {
            return;
        }
        AssemblerRecipes.Group group = selectedGroup();
        if (group == null) {
            return;
        }
        selectedRecipe = index >= 0 && index < group.recipes().size() ? index : -1;
        progress = 0;
        setChanged();
    }

    @Nullable
    public AssemblerRecipes.Group selectedGroup() {
        List<AssemblerRecipes.Group> groups = groups();
        return selectedAmmo >= 0 && selectedAmmo < groups.size() ? groups.get(selectedAmmo) : null;
    }

    @Nullable
    public AssemblerRecipes.Entry selectedEntry() {
        AssemblerRecipes.Group group = selectedGroup();
        if (group == null || selectedRecipe < 0 || selectedRecipe >= group.recipes().size()) {
            return null;
        }
        return group.recipes().get(selectedRecipe);
    }

    public int maxProgress() {
        AssemblerRecipes.Entry entry = selectedEntry();
        return entry == null ? 1 : Math.max(1, entry.ticks());
    }

    private boolean redstoneAllows(Level level, BlockPos pos) {
        boolean powered = level.hasNeighborSignal(pos);
        return switch (redstoneMode) {
            case IGNORE -> true;
            case HIGH -> powered;
            case LOW -> !powered;
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AmmoAssemblerBlockEntity assembler) {
        if (!com.taczammobox.config.FeatureFlags.ammoFactory()) {
            return;
        }
        assembler.pushOutputs(level, pos);
        if (!assembler.redstoneAllows(level, pos)) {
            assembler.reset();
            return;
        }
        AssemblerRecipes.Entry entry = assembler.selectedEntry();
        if (entry == null) {
            assembler.reset();
            return;
        }
        if (--assembler.pullCooldown <= 0) {
            assembler.pullCooldown = 10;
            assembler.pullIngredients(level, pos, entry);
        }
        if (!assembler.hasIngredients(entry) || !assembler.canOutput(entry.output())) {
            assembler.reset();
            return;
        }
        if (!com.taczammobox.util.FePower.machineTick(assembler)) {
            // Not enough FE: pause the run where it is instead of finishing it.
            return;
        }
        assembler.progress++;
        if (assembler.progress >= Math.max(1, entry.ticks())) {
            assembler.craft(entry);
            assembler.progress = 0;
            assembler.pushOutputs(level, pos);
            assembler.setChanged();
        } else if (assembler.progress == 1) {
            // Persist the start of a run, but do not dirty the chunk every single tick.
            assembler.setChanged();
        }
    }

    /** Pulls just enough of each required ingredient from containers on INPUT faces. */
    private void pullIngredients(Level level, BlockPos pos, AssemblerRecipes.Entry entry) {
        IItemHandler inputs = internalInputs;
        for (Direction direction : Direction.values()) {
            if (sides[direction.ordinal()] != SideMode.INPUT) {
                continue;
            }
            BlockEntity neighbour = level.getBlockEntity(pos.relative(direction));
            if (neighbour == null || neighbour == this) {
                continue;
            }
            neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                    .ifPresent(source -> pullFrom(source, inputs, entry));
        }
    }

    private void pullFrom(IItemHandler source, IItemHandler inputs, AssemblerRecipes.Entry entry) {
        for (AssemblerRecipes.IngredientStack requirement : entry.inputs()) {
            int need = requirement.count() - countMatching(requirement.ingredient());
            if (need <= 0) {
                continue;
            }
            for (int slot = 0; slot < source.getSlots() && need > 0; slot++) {
                ItemStack stack = source.getStackInSlot(slot);
                if (stack.isEmpty() || !requirement.ingredient().test(stack)) {
                    continue;
                }
                int take = Math.min(need, stack.getCount());
                ItemStack extracted = source.extractItem(slot, take, true);
                if (extracted.isEmpty()) {
                    continue;
                }
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(inputs, extracted, true);
                int accepted = extracted.getCount() - remainder.getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack actual = source.extractItem(slot, accepted, false);
                ItemHandlerHelper.insertItemStacked(inputs, actual, false);
                need -= actual.getCount();
            }
        }
    }

    private boolean hasIngredients(AssemblerRecipes.Entry entry) {
        for (AssemblerRecipes.IngredientStack requirement : entry.inputs()) {
            if (countMatching(requirement.ingredient()) < requirement.count()) {
                return false;
            }
        }
        return true;
    }

    private int countMatching(Ingredient ingredient) {
        int found = 0;
        for (int slot = 0; slot < INPUT_SLOTS; slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && ingredient.test(stack)) {
                found += stack.getCount();
            }
        }
        return found;
    }

    private boolean canOutput(ItemStack result) {
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(internalOutputs,
                result.copy(), true);
        return remainder.isEmpty();
    }

    private void craft(AssemblerRecipes.Entry entry) {
        for (AssemblerRecipes.IngredientStack requirement : entry.inputs()) {
            int remaining = requirement.count();
            for (int slot = 0; slot < INPUT_SLOTS && remaining > 0; slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack.isEmpty() || !requirement.ingredient().test(stack)) {
                    continue;
                }
                int taken = Math.min(remaining, stack.getCount());
                inventory.extractItem(slot, taken, false);
                remaining -= taken;
            }
        }
        ItemHandlerHelper.insertItemStacked(internalOutputs,
                entry.output().copy(), false);
    }

    private void pushOutputs(Level level, BlockPos pos) {
        boolean empty = true;
        for (int slot = INPUT_SLOTS; slot < SLOTS; slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                empty = false;
                break;
            }
        }
        if (empty) {
            // No output waiting: skip the neighbour lookups this tick.
            return;
        }
        IItemHandlerModifiable outputs = internalOutputs;
        for (Direction direction : Direction.values()) {
            if (sides[direction.ordinal()] != SideMode.OUTPUT) {
                continue;
            }
            BlockEntity neighbour = level.getBlockEntity(pos.relative(direction));
            if (neighbour == null || neighbour == this) {
                continue;
            }
            neighbour.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite())
                    .ifPresent(target -> {
                        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
                            ItemStack stack = outputs.getStackInSlot(slot);
                            if (stack.isEmpty()) {
                                continue;
                            }
                            ItemStack remainder = ItemHandlerHelper.insertItem(target, stack.copy(), false);
                            outputs.setStackInSlot(slot, remainder);
                        }
                    });
        }
    }

    private void reset() {
        if (progress != 0) {
            progress = 0;
            setChanged();
        }
    }

    public int comparatorOutput() {
        int stored = 0;
        for (int slot = 0; slot < OUTPUT_SLOTS; slot++) {
            stored += inventory.getStackInSlot(INPUT_SLOTS + slot).getCount();
        }
        return Math.min(15, stored);
    }

    @Override
    public com.taczammobox.util.EnergyBuffer energyBuffer() {
        return feBuffer;
    }

    @Override
    public String energyKey() {
        return "assembler";
    }

    @Override
    public boolean isMachineFe() {
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.putInt("Progress", progress);
        feBuffer.saveFe(tag, "Fe");
        tag.putInt("SelectedAmmo", selectedAmmo);
        tag.putInt("SelectedRecipe", selectedRecipe);
        tag.putBoolean("Locked", locked);
        int[] sideValues = new int[6];
        for (int index = 0; index < 6; index++) {
            sideValues[index] = sides[index].ordinal();
        }
        tag.putIntArray("Sides", sideValues);
        tag.putInt("Redstone", redstoneMode.ordinal());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(tag.getCompound("Inventory"));
        }
        progress = tag.getInt("Progress");
        feBuffer.loadFe(tag, "Fe");
        selectedAmmo = tag.getInt("SelectedAmmo");
        selectedRecipe = tag.getInt("SelectedRecipe");
        locked = tag.getBoolean("Locked");
        int[] sideValues = tag.getIntArray("Sides");
        if (sideValues.length == 6) {
            for (int index = 0; index < 6; index++) {
                sides[index] = SideMode.values()[Math.floorMod(sideValues[index], SideMode.values().length)];
            }
        }
        redstoneMode = RedstoneMode.values()[Math.floorMod(tag.getInt("Redstone"), RedstoneMode.values().length)];
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.taczammobox.ammo_assembler");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new AmmoAssemblerMenu(id, playerInventory, this, data);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            if (side == null) {
                logSide(null);
                return combinedOptional.cast();
            }
            SideMode mode = sides[side.ordinal()];
            logSide(side);
            return switch (mode) {
                case INPUT -> inputOptional.cast();
                case OUTPUT -> outputOptional.cast();
                case DISABLED -> LazyOptional.empty();
            };
        }
        return super.getCapability(capability, side);
    }

    private void logSide(@Nullable Direction side) {
        int index = side == null ? 6 : side.ordinal();
        if (loggedSides[index]) {
            return;
        }
        loggedSides[index] = true;
        com.taczammobox.TaczAmmoBoxMod.LOGGER.debug(
                "[taczammobox] assembler at {}: side {} queried item handler (mode={})",
                worldPosition, side == null ? "none" : side,
                side == null ? "combined" : sides[side.ordinal()]);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        inputOptional.invalidate();
        outputOptional.invalidate();
        combinedOptional.invalidate();
    }
}
