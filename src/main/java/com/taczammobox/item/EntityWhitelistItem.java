package com.taczammobox.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Records what a neutral or hostile sentry must leave alone.
 *
 * <p>Mobs are stored by entity type, but players are stored by UUID: whitelisting the
 * whole "minecraft:player" type would protect every player on a server, which is never
 * what the owner means. Right-click to add, sneak-right-click to remove.</p>
 */
public class EntityWhitelistItem extends Item {
    private static final String TAG = "Whitelist";
    /** Legacy entry: the entire player type, still honoured for old stacks. */
    private static final String PLAYER_TYPE = "minecraft:player";
    private static final String UUID_PREFIX = "uuid:";
    private static final String NAME_PREFIX = "name:";

    public EntityWhitelistItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag tagOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }

    private static void setTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static List<String> entries(ItemStack stack) {
        List<String> out = new ArrayList<>();
        CompoundTag tag = tagOf(stack);
        if (!tag.contains(TAG, ListTag.TAG_LIST)) {
            return out;
        }
        ListTag list = tag.getList(TAG, ListTag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    public static boolean contains(ItemStack stack, EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id != null && entries(stack).contains(id.toString());
    }

    /** True when the stack protects this entity (players match by UUID). */
    public static boolean contains(ItemStack stack, LivingEntity entity) {
        List<String> current = entries(stack);
        if (entity instanceof Player player) {
            if (current.contains(PLAYER_TYPE)) {
                return true;
            }
            return current.contains(UUID_PREFIX + player.getUUID());
        }
        return contains(stack, entity.getType());
    }

    public static boolean toggle(ItemStack stack, EntityType<?> type, boolean add) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return false;
        }
        List<String> current = entries(stack);
        boolean changed = add ? !current.contains(id.toString()) : current.remove(id.toString());
        if (!changed) {
            return false;
        }
        if (add) {
            current.add(id.toString());
        }
        write(stack, current);
        return true;
    }

    /** Adds or removes the entity; players are keyed by UUID, mobs by type id. */
    public static boolean toggle(ItemStack stack, LivingEntity entity, boolean add) {
        if (!(entity instanceof Player player)) {
            return toggle(stack, entity.getType(), add);
        }
        String uuidKey = UUID_PREFIX + player.getUUID();
        String nameKey = NAME_PREFIX + player.getGameProfile().getName();
        List<String> current = entries(stack);
        boolean changed;
        if (add) {
            changed = !current.contains(uuidKey);
            if (changed) {
                current.add(uuidKey);
                current.add(nameKey);
            }
        } else {
            changed = current.remove(uuidKey);
            current.remove(nameKey);
        }
        if (!changed) {
            return false;
        }
        write(stack, current);
        return true;
    }

    private static void write(ItemStack stack, List<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        CompoundTag tag = tagOf(stack);
        tag.put(TAG, list);
        setTag(stack, tag);
    }

    /** Tooltip form: player names shown as-is, mob ids as their path. */
    public static List<String> displayEntries(ItemStack stack) {
        List<String> out = new ArrayList<>();
        String pendingUuid = null;
        for (String value : entries(stack)) {
            if (value.startsWith(NAME_PREFIX)) {
                out.add(value.substring(NAME_PREFIX.length()));
                pendingUuid = null;
            } else if (value.startsWith(UUID_PREFIX)) {
                pendingUuid = value.substring(UUID_PREFIX.length());
            } else if (PLAYER_TYPE.equals(value)) {
                out.add("player");
            } else {
                out.add(value);
            }
        }
        if (pendingUuid != null) {
            out.add(pendingUuid.length() > 8 ? pendingUuid.substring(0, 8) + "..." : pendingUuid);
        }
        return out;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        Level level = player.level();
        boolean add = !player.isShiftKeyDown();
        // Write on both sides: in creative the client's copy wins the sync, so a
        // server-only edit is silently reverted and the tooltip stays empty.
        boolean changed = toggle(stack, target, add);
        if (level.isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }
        if (changed) {
            String what = target instanceof Player
                    ? target.getDisplayName().getString()
                    : String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()));
            player.displayClientMessage(Component.translatable(
                    add ? "item.taczammobox.entity_whitelist.added"
                            : "item.taczammobox.entity_whitelist.removed",
                    what), true);
            // Force the edited stack back to the client: in creative the client's copy
            // wins the next sync, which silently reverted the tooltip before.
            player.getInventory().setChanged();
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.containerMenu.broadcastChanges();
                serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                        serverPlayer.containerMenu.containerId,
                        serverPlayer.containerMenu.incrementStateId(),
                        36 + serverPlayer.getInventory().selected,
                        stack));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        List<String> list = displayEntries(stack);
        if (list.isEmpty()) {
            tooltip.add(Component.translatable("item.taczammobox.entity_whitelist.empty")
                    .withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        int shown = Math.min(5, list.size());
        for (int i = 0; i < shown; i++) {
            tooltip.add(Component.literal(list.get(i)).withStyle(ChatFormatting.GREEN));
        }
        if (list.size() > shown) {
            tooltip.add(Component.literal("+" + (list.size() - shown) + " ...")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
