package com.taczammobox.util;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.taczammobox.AmmoType;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.api.AmmoBoxCapacityApi;
import com.taczammobox.compat.CuriosCompat;
import com.taczammobox.compat.DCSharpCompat;
import com.taczammobox.config.WasteSettings;
import com.taczammobox.item.PackagedAmmo;
import com.taczammobox.registry.AmmoTypes;
import com.taczammobox.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AmmoBoxHelper {
    public static final int BOXES_PER_CRATE = 9;
    private static final int FALLBACK_ROUNDS = 60;
    private static final Map<String, Integer> CAPACITY_CACHE = new HashMap<>();
    /** Result cache keyed by the item itself, checked before any string building. */
    private record CapacityKey(net.minecraft.world.item.Item item, int level,
                               net.minecraft.resources.ResourceLocation ammo) {
    }
    private record CapacityResult(int generation, int value) {
    }
    private static final Map<CapacityKey, CapacityResult> CAPACITY_FAST = new HashMap<>();
    /** Set once the optional capacity API could not be loaded; keeps the tick path cheap. */
    private static boolean CAPACITY_API_FAILED;

    private AmmoBoxHelper() {
    }

    /**
     * One box holds exactly one stack of the ammo type, using TACZ's own
     * {@code stack_size} (gun packs are free to change it per ammo).
     */
    public static int roundsPerBox(AmmoType type) {
        return TimelessAPI.getCommonAmmoIndex(type.ammoId())
                .map(CommonAmmoIndex::getStackSize)
                .orElse(FALLBACK_ROUNDS);
    }

    public static boolean unbox(Level level, Player player, ItemStack boxStack, AmmoType type, int boxes) {
        if (level.isClientSide) {
            return true;
        }
        if (boxStack.getCount() < boxes) {
            return false;
        }
        ItemStack ammo = AmmoItemBuilder.create()
                .setId(type.ammoId())
                .setCount(roundsPerBox(type) * boxes)
                .build();
        boxStack.shrink(boxes);
        ItemHandlerHelper.giveItemToPlayer(player, ammo);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    public static boolean unboxBoxes(Level level, Player player, ItemStack crateStack, AmmoType type, int boxes) {
        if (level.isClientSide) {
            return true;
        }
        if (crateStack.isEmpty()) {
            return false;
        }
        ItemStack boxStack = new ItemStack(ModItems.box(type.ammoId()), boxes);
        crateStack.shrink(1);
        ItemHandlerHelper.giveItemToPlayer(player, boxStack);
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    public static boolean fillAmmoBox(Level level, Player player, ItemStack source, AmmoType type, int boxes) {
        if (level.isClientSide) {
            return true;
        }
        if (source.isEmpty()) {
            return false;
        }
        ItemStack refillTemplate = source.copy();
        refillTemplate.setCount(1);
        boolean fromHand = source == player.getMainHandItem();
        int rounds = roundsPerBox(type) * boxes;
        boolean waste = WasteSettings.waste();
        BoxTarget target = findTargetBox(player, type, waste ? 1 : rounds);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
            return false;
        }

        ItemStack candidate = target.handler().getStackInSlot(target.slot());
        if (!(candidate.getItem() instanceof IAmmoBox ammoBox)) {
            return false;
        }
        int capacity = capacity(ammoBox, candidate, type);
        int current = ammoBox.getAmmoCount(candidate);
        int[] space = {capacity - current};
        int added = 0;
        while (space[0] > 0 && !source.isEmpty()) {
            int toAdd = packageAmount(space[0], rounds, waste);
            if (toAdd <= 0) {
                break;
            }
            source.shrink(1);
            added += toAdd;
            space[0] -= toAdd;
            if (waste && toAdd < rounds) {
                break;
            }
        }
        if (space[0] > 0) {
            added += consumePackages(player, refillTemplate, rounds, space, waste);
        }
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
            return false;
        }

        ammoBox.setAmmoId(candidate, type.ammoId());
        ammoBox.setAmmoCount(candidate, current + added);
        writeBack(target.handler(), target.slot(), candidate);
        if (fromHand && source.isEmpty()) {
            refillHand(player, refillTemplate);
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    private static int packageAmount(int space, int rounds, boolean waste) {
        if (waste) {
            return Math.min(space, rounds);
        }
        return space >= rounds ? rounds : 0;
    }

    /** Consume matching packages from the player's inventory/Curios/nested backpacks. */
    private static int consumePackages(Player player, ItemStack template, int rounds, int[] space, boolean waste) {
        int added = 0;
        outer:
        for (IItemHandler inventory : ammoBoxHandlers(player)) {
            for (int i = 0; i < inventory.getSlots(); i++) {
                while (space[0] > 0) {
                    ItemStack candidate = inventory.getStackInSlot(i);
                    if (!samePackage(candidate, template)) {
                        break;
                    }
                    int toAdd = packageAmount(space[0], rounds, waste);
                    if (toAdd <= 0) {
                        break outer;
                    }
                    ItemStack extracted = inventory.extractItem(i, 1, false);
                    if (extracted.isEmpty()) {
                        break;
                    }
                    added += toAdd;
                    space[0] -= toAdd;
                    if (waste && toAdd < rounds) {
                        break outer;
                    }
                }
            }
        }
        return added;
    }

    private static boolean samePackage(ItemStack candidate, ItemStack template) {
        if (!(candidate.getItem() instanceof PackagedAmmo candidatePackage)
                || !(template.getItem() instanceof PackagedAmmo templatePackage)) {
            return false;
        }
        return candidatePackage.boxesPerItem() == templatePackage.boxesPerItem()
                && candidatePackage.getType().ammoId().equals(templatePackage.getType().ammoId())
                && ItemStack.isSameItemSameTags(candidate, template);
    }

    /**
     * Fill a matching ammo box from a held stack of loose TACZ ammo. Unlike a
     * package this never "wastes": it transfers as much as the box can hold and
     * leaves the remainder in the player's hand.
     */
    public static boolean fillFromLooseAmmo(Level level, Player player, ItemStack ammoStack) {
        if (level.isClientSide) {
            return true;
        }
        if (!(ammoStack.getItem() instanceof IAmmo ammoItem) || ammoStack.isEmpty()) {
            return false;
        }
        ResourceLocation ammoId = ammoItem.getAmmoId(ammoStack);
        AmmoType type = AmmoTypes.byId(ammoId);
        if (type == null) {
            return false;
        }
        ItemStack refillTemplate = ammoStack.copy();
        refillTemplate.setCount(1);
        boolean fromHand = ammoStack == player.getMainHandItem();
        BoxTarget target = findTargetBox(player, type, 1);
        if (target == null) {
            player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
            return false;
        }

        ItemStack candidate = target.handler().getStackInSlot(target.slot());
        if (!(candidate.getItem() instanceof IAmmoBox ammoBox)) {
            return false;
        }
        int space = capacity(ammoBox, candidate, type) - ammoBox.getAmmoCount(candidate);
        if (space <= 0) {
            player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
            return false;
        }
        int added = Math.min(space, ammoStack.getCount());
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("message.taczammobox.no_space"), true);
            return false;
        }
        if (!player.isCreative()) {
            ammoStack.shrink(added);
            int remainingSpace = space - added;
            if (remainingSpace > 0) {
                added += consumeOtherLooseAmmo(player, type, remainingSpace);
            }
        }
        ammoBox.setAmmoId(candidate, type.ammoId());
        ammoBox.setAmmoCount(candidate, ammoBox.getAmmoCount(candidate) + added);
        writeBack(target.handler(), target.slot(), candidate);
        if (!player.isCreative() && fromHand && ammoStack.isEmpty()) {
            refillHand(player, refillTemplate);
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    /**
     * One-click packing: turn full stacks of loose ammo in the player inventory,
     * Curios and the currently open container into new box items. A partial stack
     * is left in place; this never fills existing TACZ ammo boxes.
     */
    public static int packLooseAmmo(Level level, Player player) {
        if (level.isClientSide) {
            return 0;
        }
        if (!WasteSettings.oneKeyPack()) {
            player.displayClientMessage(Component.translatable("command.taczammobox.pack.disabled"), true);
            return 0;
        }
        List<BoxTarget> sources = new ArrayList<>();
        for (IItemHandler handler : ammoBoxHandlers(player)) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                addTarget(sources, handler, slot);
            }
        }

        boolean hasLoose = false;
        boolean hasFull = false;
        int boxed = 0;
        for (BoxTarget source : sources) {
            ItemStack stack = source.handler().getStackInSlot(source.slot());
            if (!(stack.getItem() instanceof IAmmo ammoItem) || stack.isEmpty()) {
                continue;
            }
            hasLoose = true;
            AmmoType type = AmmoTypes.byId(ammoItem.getAmmoId(stack));
            if (type == null) {
                continue;
            }
            int rounds = roundsPerBox(type);
            if (rounds <= 0) {
                continue;
            }
            if (stack.getCount() >= rounds) {
                hasFull = true;
            }
            Item boxItem = ModItems.box(type.ammoId());
            if (boxItem == null) {
                continue;
            }

            List<IItemHandler> outputs = new ArrayList<>();
            outputs.add(source.handler());
            for (IItemHandler handler : ammoBoxHandlers(player)) {
                if (!outputs.contains(handler)) {
                    outputs.add(handler);
                }
            }

            while (true) {
                ItemStack current = source.handler().getStackInSlot(source.slot());
                if (!(current.getItem() instanceof IAmmo currentAmmo) || current.isEmpty()
                        || !currentAmmo.getAmmoId(current).equals(type.ammoId())
                        || current.getCount() < rounds) {
                    break;
                }
                ItemStack boxStack = new ItemStack(boxItem);

                if (current.getCount() == rounds) {
                    ItemStack extracted = source.handler().extractItem(source.slot(), rounds, false);
                    if (extracted.isEmpty()) {
                        break;
                    }
                    // Use the normal stacked insertion path. Inserting directly
                    // into the source slot would create one box per inventory
                    // slot instead of merging with existing box stacks.
                    if (insertInto(outputs, boxStack)) {
                        boxed++;
                    } else {
                        refund(player, source, extracted);
                    }
                    break;
                }

                ItemStack simulated = ItemHandlerHelper.insertItemStacked(outputs.get(0), boxStack.copy(), true);
                boolean hasRoom = simulated.isEmpty();
                if (!hasRoom) {
                    for (int i = 1; i < outputs.size() && !hasRoom; i++) {
                        hasRoom = ItemHandlerHelper.insertItemStacked(outputs.get(i), boxStack.copy(), true).isEmpty();
                    }
                }
                if (!hasRoom) {
                    break;
                }

                ItemStack extracted = source.handler().extractItem(source.slot(), rounds, false);
                if (extracted.isEmpty()) {
                    break;
                }
                if (insertInto(outputs, boxStack)) {
                    boxed++;
                } else {
                    refund(player, source, extracted);
                    break;
                }
            }
        }

        if (boxed <= 0) {
            player.displayClientMessage(Component.translatable(!hasLoose
                    ? "command.taczammobox.pack.no_ammo"
                    : !hasFull
                    ? "command.taczammobox.pack.no_full"
                    : "command.taczammobox.pack.no_space"), true);
            return 0;
        }
        int total = boxed;
        player.displayClientMessage(Component.translatable("command.taczammobox.pack.done", total), true);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return boxed;
    }

    private static boolean insertInto(List<IItemHandler> outputs, ItemStack stack) {
        // Prefer merging into existing box stacks in every handler before
        // using an empty slot. Otherwise a full inventory can turn every
        // source slot into a separate one-box stack.
        for (IItemHandler output : outputs) {
            for (int slot = 0; slot < output.getSlots(); slot++) {
                ItemStack existing = output.getStackInSlot(slot);
                if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack)) {
                    if (output.insertItem(slot, stack.copy(), false).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        for (IItemHandler output : outputs) {
            if (ItemHandlerHelper.insertItemStacked(output, stack.copy(), false).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void refund(Player player, BoxTarget source, ItemStack ammo) {
        ItemStack remainder = source.handler().insertItem(source.slot(), ammo.copy(), false);
        if (!remainder.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player, remainder);
        }
    }

    /** Loose ammo is never wasted: keep pulling matching stacks until the box is full or they run out. */
    private static int consumeOtherLooseAmmo(Player player, AmmoType type, int needed) {
        int moved = 0;
        for (IItemHandler handler : ammoBoxHandlers(player)) {
            for (int slot = 0; slot < handler.getSlots() && needed > 0; slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (!(stack.getItem() instanceof IAmmo ammo) || stack.isEmpty()) {
                    continue;
                }
                if (!ammo.getAmmoId(stack).equals(type.ammoId())) {
                    continue;
                }
                int take = Math.min(needed, stack.getCount());
                ItemStack extracted = handler.extractItem(slot, take, false);
                if (extracted.isEmpty()) {
                    continue;
                }
                moved += extracted.getCount();
                needed -= extracted.getCount();
            }
            if (needed <= 0) {
                break;
            }
        }
        return moved;
    }

    private static List<IItemHandler> ammoBoxHandlers(Player player) {
        List<IItemHandler> handlers = new ArrayList<>();
        // Use the actual player inventory directly. Some capability wrappers
        // return copies, which makes writes to a box in the main inventory/hand
        // silently disappear.
        IItemHandler main = new InvWrapper(player.getInventory());
        handlers.add(main);

        List<IItemHandler> curiosHandlers = new ArrayList<>();
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.addEquipped(player, curiosHandlers);
            for (IItemHandler curios : curiosHandlers) {
                if (!handlers.contains(curios)) {
                    handlers.add(curios);
                }
            }
        }

        boolean containerOpen = player.containerMenu != null && player.containerMenu != player.inventoryMenu;
        if (containerOpen) {
            // Only the currently opened container is scanned. Nested backpacks
            // (backpack inside backpack) are intentionally ignored.
            ContainerSlotHandler openContainer = new ContainerSlotHandler(player.containerMenu, player);
            if (!openContainer.isEmpty()) {
                handlers.add(openContainer);
            }
        }
        return handlers;
    }

    private record BoxTarget(IItemHandler handler, int slot) {
    }

    private static BoxTarget findTargetBox(Player player, AmmoType type, int minSpace) {
        for (BoxTarget target : orderedBoxTargets(player)) {
            ItemStack candidate = target.handler().getStackInSlot(target.slot());
            if (!(candidate.getItem() instanceof IAmmoBox ammoBox)) {
                continue;
            }
            if (ammoBox.isCreative(candidate) || ammoBox.isAllTypeCreative(candidate)) {
                continue;
            }
            ResourceLocation boxAmmoId = ammoBox.getAmmoId(candidate);
            boolean empty = boxAmmoId.equals(DefaultAssets.EMPTY_AMMO_ID);
            if (!empty && !boxAmmoId.equals(type.ammoId())) {
                continue;
            }
            int space = capacity(ammoBox, candidate, type) - ammoBox.getAmmoCount(candidate);
            if (space <= 0 || space < minSpace) {
                continue;
            }
            if (!(target.handler() instanceof IItemHandlerModifiable)) {
                continue;
            }
            return target;
        }
        return null;
    }

    private static List<BoxTarget> orderedBoxTargets(Player player) {
        List<BoxTarget> targets = new ArrayList<>();
        IItemHandler main = new InvWrapper(player.getInventory());

        List<IItemHandler> curiosHandlers = new ArrayList<>();
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.addEquipped(player, curiosHandlers);
        }

        ContainerSlotHandler openContainer = null;
        if (player.containerMenu != null && player.containerMenu != player.inventoryMenu) {
            ContainerSlotHandler candidate = new ContainerSlotHandler(player.containerMenu, player);
            if (!candidate.isEmpty()) {
                openContainer = candidate;
            }
        }

        for (String group : WasteSettings.boxPriority()) {
            switch (group) {
                case "main_hand" -> addTarget(targets, main, player.getInventory().selected);
                case "inventory" -> {
                    for (int slot = 0; slot < main.getSlots(); slot++) {
                        addTarget(targets, main, slot);
                    }
                }
                case "curios" -> {
                    for (IItemHandler curios : curiosHandlers) {
                        for (int slot = 0; slot < curios.getSlots(); slot++) {
                            addTarget(targets, curios, slot);
                        }
                    }
                }
                case "open_container" -> {
                    if (openContainer != null) {
                        for (int slot = 0; slot < openContainer.getSlots(); slot++) {
                            addTarget(targets, openContainer, slot);
                        }
                    }
                }
                default -> {
                    // Ignore unknown entries; the config loader validates them.
                }
            }
        }
        return targets;
    }

    private static void addTarget(List<BoxTarget> targets, IItemHandler handler, int slot) {
        for (BoxTarget target : targets) {
            if (target.handler() == handler && target.slot() == slot) {
                return;
            }
        }
        targets.add(new BoxTarget(handler, slot));
    }

    private static void writeBack(IItemHandler handler, int slot, ItemStack stack) {
        if (handler instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, stack);
        }
    }

    /**
     * If a fill consumed the last item in the main hand, move one matching stack
     * from the player inventory, Curios or a nested backpack into the hand.
     */
    private static void refillHand(Player player, ItemStack template) {
        if (!WasteSettings.autoRefill()) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || template.isEmpty()
                || !serverPlayer.getMainHandItem().isEmpty()) {
            return;
        }
        Inventory inventory = serverPlayer.getInventory();
        int selected = inventory.selected;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i == selected || (i >= 36 && i < 40)) {
                continue;
            }
            ItemStack candidate = inventory.getItem(i);
            if (!matches(candidate, template)) {
                continue;
            }
            int move = Math.min(candidate.getCount(), candidate.getMaxStackSize());
            ItemStack moved = candidate.split(move);
            inventory.setItem(i, candidate);
            inventory.setItem(selected, moved);
            inventory.setChanged();
            return;
        }

        List<IItemHandler> extras = new ArrayList<>();
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.addEquipped(serverPlayer, extras);
        }
        for (IItemHandler handler : extras) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack candidate = handler.getStackInSlot(slot);
                if (!matches(candidate, template)) {
                    continue;
                }
                int move = Math.min(candidate.getCount(), candidate.getMaxStackSize());
                ItemStack extracted = handler.extractItem(slot, move, false);
                if (extracted.isEmpty()) {
                    continue;
                }
                serverPlayer.setItemInHand(InteractionHand.MAIN_HAND, extracted);
                return;
            }
        }
    }

    private static boolean matches(ItemStack candidate, ItemStack template) {
        if (candidate.isEmpty() || template.isEmpty()) {
            return false;
        }
        if (candidate.getItem() instanceof IAmmo candidateAmmo
                && template.getItem() instanceof IAmmo templateAmmo) {
            return candidateAmmo.getAmmoId(candidate).equals(templateAmmo.getAmmoId(template));
        }
        return ItemStack.isSameItemSameTags(candidate, template);
    }

    public static int capacity(IAmmoBox ammoBox, ItemStack stack, AmmoType type) {
        // The loader asks for this several times per tick; answer from the triple-keyed
        // cache before doing any registry lookup, config lookup or string building.
        CapacityKey fastKey = new CapacityKey(stack.getItem(), ammoBox.getAmmoLevel(stack), type.ammoId());
        CapacityResult fast = CAPACITY_FAST.get(fastKey);
        if (fast != null && fast.generation() == WasteSettings.capacityGeneration()) {
            return fast.value();
        }
        int computed = computeCapacity(ammoBox, stack, type);
        CAPACITY_FAST.put(fastKey, new CapacityResult(WasteSettings.capacityGeneration(), computed));
        return computed;
    }

    private static int computeCapacity(IAmmoBox ammoBox, ItemStack stack, AmmoType type) {
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int level = ammoBox.getAmmoLevel(stack);
        Integer override = WasteSettings.boxCapacity(itemId, level, type.ammoId());
        if (override != null) {
            return override;
        }
        int formula = roundsPerBox(type) * SyncConfig.AMMO_BOX_STACK_SIZE.get() * (level + 1);
        Double multiplier = WasteSettings.boxCapacityMultiplier(itemId, level, type.ammoId());
        if (multiplier != null) {
            return Math.max(1, WasteSettings.roundCapacity(formula * multiplier));
        }
        Integer dataCapacity = AmmoTypes.capacityFor(type.ammoId(), level);
        if (dataCapacity != null) {
            return dataCapacity;
        }
        Double dataMultiplier = AmmoTypes.multiplierFor(type.ammoId(), level);
        if (dataMultiplier != null) {
            return Math.max(1, WasteSettings.roundCapacity(formula * dataMultiplier));
        }
        if (!CAPACITY_API_FAILED) {
            try {
                Integer provided = AmmoBoxCapacityApi.findCapacity(ammoBox, stack, type, level, formula);
                if (provided != null) {
                    return provided;
                }
            } catch (Throwable throwable) {
                // A broken classpath (for example a jar swapped under a running game) must
                // not take the server down; fall back to the built-in capacities.
                CAPACITY_API_FAILED = true;
                TaczAmmoBoxMod.LOGGER.warn(
                        "AmmoBoxCapacityApi is unavailable, falling back to built-in capacities", throwable);
            }
        }
        int dcsharpStacks = DCSharpCompat.stackCountForLevel(level);
        if (dcsharpStacks > 0) {
            return Math.max(1, roundsPerBox(type) * dcsharpStacks);
        }

        String key = itemId + "|" + level + "|" + type.ammoId();
        Integer cached = CAPACITY_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        int detected = probeCapacity(ammoBox, stack, formula);
        if (detected != formula && formula > 0) {
            double exactRatio = (double) detected / formula;
            double ratio = findSimpleMultiplier(formula, detected, exactRatio);
            String keyBase = itemId + "#" + level + "#" + type.ammoId();
            if (!Double.isNaN(ratio)) {
                TaczAmmoBoxMod.LOGGER.info(
                        "Detected custom ammo box multiplier {} for {} (formula was {}, detected {})",
                        ratio, key, formula, detected);
                if (isServerThread()) {
                    WasteSettings.recordDetectedMultiplier(itemId + "#" + level, ratio);
                }
            } else {
                // The capacity is not a clean multiple of the formula (additive or
                // mixed change); store the exact absolute value instead.
                TaczAmmoBoxMod.LOGGER.info(
                        "Detected custom ammo box capacity {} for {} (formula was {}, not a clean multiplier)",
                        detected, key, formula);
                if (isServerThread()) {
                    WasteSettings.recordDetectedCapacity(keyBase, detected);
                }
            }
        }
        CAPACITY_CACHE.put(key, detected);
        return detected;
    }

    /** Find a short decimal multiplier that reproduces the detected capacity. */
    private static double findSimpleMultiplier(int formula, int detected, double exact) {
        double twoDecimals = findMultiplier(formula, detected, exact, 100.0, 200);
        if (!Double.isNaN(twoDecimals)) {
            return twoDecimals;
        }
        return findMultiplier(formula, detected, exact, 1000.0, 150);
    }

    private static double findMultiplier(int formula, int detected, double exact, double scale, int radius) {
        int center = (int) Math.round(exact * scale);
        for (int delta = 0; delta <= radius; delta++) {
            for (int sign : new int[]{1, -1}) {
                int scaled = center + sign * delta;
                if (scaled <= 0) {
                    continue;
                }
                double candidate = scaled / scale;
                if (WasteSettings.roundCapacity(formula * candidate) == detected) {
                    return candidate;
                }
            }
        }
        return Double.NaN;
    }

    private static boolean isServerThread() {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.isSameThread();
    }

    public static void clearCapacityCache() {
        CAPACITY_CACHE.clear();
        CAPACITY_FAST.clear();
    }

    /**
     * TACZ's IAmmoBox has no max-capacity method. A box implementation that
     * clamps setAmmoCount can still be queried safely on a copy; if it does not
     * clamp, fall back to TACZ's formula.
     */
    private static int probeCapacity(IAmmoBox ammoBox, ItemStack stack, int formula) {
        try {
            ItemStack probe = stack.copy();
            ammoBox.setAmmoCount(probe, 1_000_000);
            int read = ammoBox.getAmmoCount(probe);
            if (read > 0 && read < 1_000_000) {
                return read;
            }
        } catch (RuntimeException exception) {
            TaczAmmoBoxMod.LOGGER.debug("Could not probe ammo box capacity, using formula", exception);
        }
        return formula;
    }
}
