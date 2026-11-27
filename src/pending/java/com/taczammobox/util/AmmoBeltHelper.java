package com.taczammobox.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.compat.CuriosCompat;
import com.taczammobox.config.WasteSettings;
import com.taczammobox.item.AmmoBeltItem;
import com.taczammobox.item.PackagedAmmo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side belt feeding for the main-hand TACZ gun. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID)
public final class AmmoBeltHelper {
    /**
     * Inventory slot the belt was found in last time. Feeding runs on every tick the
     * magazine is not full, which is most of a firefight, so re-checking one remembered
     * slot beats scanning 36 slots and the Curios inventory each tick.
     */
    private static final Map<UUID, Integer> BELT_SLOT = new HashMap<>();
    /** Curios is a capability query; without a belt there, only retry a few times a second. */
    private static final Map<UUID, Long> CURIO_RETRY = new HashMap<>();
    private static final long CURIO_RETRY_TICKS = 5L;

    private AmmoBeltHelper() {
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(
            net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        BELT_SLOT.remove(id);
        CURIO_RETRY.remove(id);
    }

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || event.player.level().isClientSide
                || event.player.isSpectator()) {
            return;
        }
        if (!com.taczammobox.config.FeatureFlags.belt()) {
            return;
        }
        feed(event.player);
    }

    private static void feed(Player player) {
        ItemStack gunStack = player.getMainHandItem();
        IGun gun = IGun.getIGunOrNull(gunStack);
        if (gun == null) {
            return;
        }
        if (gun.hasHeatData(gunStack) && gun.isOverheatLocked(gunStack)) {
            return;
        }
        CommonGunIndex index = TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack)).orElse(null);
        if (index == null) {
            return;
        }
        GunData data = index.getGunData();
        ResourceLocation ammoId = data.getAmmoId();
        // Tier magazines hold more than the gun's stock ammo_amount; the belt must fill up
        // to the real capacity or it would stop feeding once the stock number is reached.
        int magazine = data.getAmmoAmount();
        AutoFireTier tier = AutoFireTier.of(gunStack);
        if (tier != null && tier.isInfinite()) {
            // Infinite magazines never spend a round, so there is nothing for the belt to
            // do; returning here also keeps it from trying to fill up to a bigger number.
            return;
        }
        if (tier != null && data.getBolt() == Bolt.MANUAL_ACTION) {
            magazine = tier.capacity();
        }
        if (ammoId == null || magazine <= 0) {
            return;
        }
        int current = gun.getCurrentAmmoCount(gunStack);
        if (current >= magazine) {
            // Full magazine is the common case; search the inventory only when the
            // belt actually has room to fill.
            return;
        }
        ItemStack belt = findBelt(player);
        if (belt.isEmpty()) {
            return;
        }

        ResourceLocation storedId = AmmoBeltItem.storedAmmoId(belt);
        int stored = AmmoBeltItem.storedRounds(belt);
        if (stored > 0 && storedId != null && !storedId.equals(ammoId)) {
            // The belt only carries one ammo type at a time.
            return;
        }
        if (stored <= 0) {
            int loaded = consumeAmmo(player, ammoId);
            if (loaded <= 0) {
                return;
            }
            stored = loaded;
            int maxStore = WasteSettings.beltMaxStore();
            if (maxStore > 0 && stored > maxStore) {
                stored = maxStore;
            }
            AmmoBeltItem.store(belt, ammoId, stored);
        }

        IGunOperator operator = IGunOperator.fromLivingEntity(player);
        ReloadState reload = operator.getSynReloadState();
        if (reload.getStateType().isReloading()) {
            if (reload.getStateType().isReloadingEmpty()) {
                operator.cancelReload();
            } else {
                return;
            }
        }

        int toFeed = Math.min(magazine - current, stored);
        if (toFeed <= 0) {
            return;
        }
        gun.setCurrentAmmoCount(gunStack, current + toFeed);
        gun.setBulletInBarrel(gunStack, true);
        AmmoBeltItem.store(belt, ammoId, stored - toFeed);
        if (stored - toFeed <= 0) {
            AmmoBeltItem.clearStore(belt);
        }
        player.getInventory().setChanged();
        if (player.containerMenu != null) {
            player.containerMenu.broadcastChanges();
        }
    }

    private static ItemStack findBelt(Player player) {
        UUID id = player.getUUID();
        Integer remembered = BELT_SLOT.get(id);
        if (remembered != null) {
            ItemStack cached = player.getInventory().getItem(remembered);
            if (cached.getItem() instanceof AmmoBeltItem) {
                return cached;
            }
            BELT_SLOT.remove(id);
        }
        // Straight inventory scan first: it covers almost every player and does not
        // allocate a handler list just to look for one item.
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getItem() instanceof AmmoBeltItem) {
                BELT_SLOT.put(id, slot);
                return stack;
            }
        }
        if (!ModList.get().isLoaded("curios")) {
            return ItemStack.EMPTY;
        }
        long now = player.level().getGameTime();
        Long retryAt = CURIO_RETRY.get(id);
        if (retryAt != null && now < retryAt) {
            return ItemStack.EMPTY;
        }
        ItemStack found = CuriosCompat.findCurio(player, stack -> stack.getItem() instanceof AmmoBeltItem);
        if (found.isEmpty()) {
            CURIO_RETRY.put(id, now + CURIO_RETRY_TICKS);
        } else {
            CURIO_RETRY.remove(id);
        }
        return found;
    }

    private static int consumeAmmo(Player player, ResourceLocation ammoId) {
        for (IItemHandler handler : handlers(player)) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                ItemStack stack = handler.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                // Our own compressed box/crate.
                if (stack.getItem() instanceof PackagedAmmo pkg) {
                    if (!pkg.getType().ammoId().equals(ammoId)) {
                        continue;
                    }
                    int rounds = AmmoBeltItem.roundsPerItem(pkg.getType(), pkg.boxesPerItem());
                    if (!handler.extractItem(slot, 1, false).isEmpty()) {
                        return rounds;
                    }
                    continue;
                }
                // TACZ native ammo box, including the normal 180/360/540 round boxes.
                if (stack.getItem() instanceof IAmmoBox box) {
                    if (box.isCreative(stack) || box.isAllTypeCreative(stack)
                            || !ammoId.equals(box.getAmmoId(stack))) {
                        continue;
                    }
                    int rounds = box.getAmmoCount(stack);
                    if (rounds <= 0) {
                        continue;
                    }
                    if (!handler.extractItem(slot, 1, false).isEmpty()) {
                        return rounds;
                    }
                    continue;
                }
                // Loose TACZ ammo: one item is one round.
                if (stack.getItem() instanceof IAmmo ammo && ammoId.equals(ammo.getAmmoId(stack))) {
                    int count = stack.getCount();
                    if (!handler.extractItem(slot, count, false).isEmpty()) {
                        return count;
                    }
                }
            }
        }
        return 0;
    }

    private static List<IItemHandler> handlers(Player player) {
        List<IItemHandler> handlers = new ArrayList<>();
        handlers.add(new InvWrapper(player.getInventory()));
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.addEquipped(player, handlers);
        }
        return handlers;
    }
}
