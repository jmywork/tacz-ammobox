import pathlib

NL = chr(10)
root = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
java = root / "src" / "main" / "java" / "com" / "taczammobox"


def write(rel, text):
    p = java / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text, encoding="utf-8", newline=NL)


write("block/SentryBlock.java", '''package com.taczammobox.block;

import com.taczammobox.entity.SentryVariant;
import com.taczammobox.menu.SentryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** A placeable sentry: one block, the model is drawn by the sentry block renderer. */
public class SentryBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Shapes.box(0.1D, 0.0D, 0.1D, 0.9D, 1.0D, 0.9D);

    private final SentryVariant variant;

    public SentryBlock(SentryVariant variant, Properties properties) {
        super(properties.strength(2.0F).sound(SoundType.METAL).noOcclusion());
        this.variant = variant;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public SentryVariant variant() {
        return this.variant;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        SentryBlockEntity sentry = new SentryBlockEntity(pos, state);
        sentry.setHomeYaw(state.getValue(FACING).toYRot());
        sentry.setGimbal(state.getValue(FACING).toYRot());
        return sentry;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                              BlockHitResult hit) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new SentryMenu(id, inventory, pos),
                    Component.translatable("container.taczammobox.sentry")), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SentryBlockEntity sentry) {
            for (int i = 0; i < sentry.getSlots(); i++) {
                var stack = sentry.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    Block.popResource(level, pos, stack);
                }
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                 BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof SentryBlockEntity sentry) {
                sentry.serverTick();
            }
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable net.minecraft.world.entity.LivingEntity placer,
                            net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer != null && level.getBlockEntity(pos) instanceof SentryBlockEntity sentry) {
            sentry.setOwner(placer.getUUID());
        }
    }
}
''')

write("menu/SlotItemHandlerFiltered.java", '''package com.taczammobox.menu;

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
''')

write("menu/SentryMenu.java", '''package com.taczammobox.menu;

import com.tacz.guns.api.item.IGun;
import com.taczammobox.block.SentryBlockEntity;
import com.taczammobox.entity.SentryVariant;
import com.taczammobox.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Machine-style panel: one gun slot on its own row, five ammo slots below.
 */
public class SentryMenu extends AbstractContainerMenu {
    public static final int GUN_X = 79;
    public static final int GUN_Y = 14;
    public static final int AMMO_Y = 38;
    public static final int AMMO_X0 = 38;
    public static final int AMMO_STEP = 20;

    public static final int WHITELIST_INDEX = SentryBlockEntity.WHITELIST_SLOT;
    public static final int WHITELIST_X = 152;
    public static final int WHITELIST_Y = 14;

    private final SentryBlockEntity sentry;
    private final BlockPos pos;

    public SentryMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public SentryMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModMenus.SENTRY.get(), id);
        this.pos = pos;
        this.sentry = inventory.player.level().getBlockEntity(pos) instanceof SentryBlockEntity found
                ? found : null;
        if (this.sentry != null) {
            this.addSlot(new SlotItemHandler(this.sentry, 0, GUN_X, GUN_Y) {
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
                this.addSlot(new SlotItemHandler(this.sentry, index, AMMO_X0 + i * AMMO_STEP, AMMO_Y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        if (com.tacz.guns.api.item.IAmmo.getIAmmoOrNull(stack) != null) {
                            return true;
                        }
                        if (stack.getItem() instanceof com.tacz.guns.api.item.IAmmoBox) {
                            return true;
                        }
                        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                        return id.getPath().contains("ammo");
                    }
                });
            }
            // Only the neutral sentry uses a whitelist, so only it gets the slot.
            if (this.sentry.variant() == SentryVariant.NEUTRAL) {
                this.addSlot(new SlotItemHandlerFiltered(this.sentry, SentryBlockEntity.WHITELIST_SLOT,
                        WHITELIST_X, WHITELIST_Y,
                        stack -> stack.getItem() instanceof com.taczammobox.item.EntityWhitelistItem));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 74 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 132));
        }
    }

    /** True when this menu belongs to a neutral sentry (the only variant with a whitelist). */
    public boolean hasWhitelistSlot() {
        return this.sentry != null && this.sentry.variant() == SentryVariant.NEUTRAL;
    }

    public SentryBlockEntity sentry() {
        return this.sentry;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.sentry != null
                && this.sentry.getLevel() != null
                && !this.sentry.isRemoved()
                && player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D,
                this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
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
''')

write("registry/ModBlockEntities.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SentryBlockEntity>> SENTRY =
            BLOCK_ENTITIES.register("sentry", () -> BlockEntityType.Builder.of(SentryBlockEntity::new,
                    ModBlocks.SENTRY_FRIENDLY.get(),
                    ModBlocks.SENTRY_NEUTRAL.get(),
                    ModBlocks.SENTRY_HOSTILE.get()).build(null));

    private ModBlockEntities() {
    }

    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
''')

write("registry/ModEntities.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.entity.SentryAnchorEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SentryAnchorEntity>> SENTRY_ANCHOR =
            ENTITIES.register("sentry_anchor", () -> EntityType.Builder
                    .<SentryAnchorEntity>of(SentryAnchorEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .noSummon()
                    .clientTrackingRange(32)
                    .updateInterval(10)
                    .build(TaczAmmoBoxMod.MOD_ID + ":sentry_anchor"));

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
''')

write("registry/ModMenus.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.menu.SentryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<SentryMenu>> SENTRY =
            MENUS.register("sentry", () -> IMenuTypeExtension.create(SentryMenu::new));

    private ModMenus() {
    }

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }
}
''')

write("registry/ModSounds.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sentry feedback sounds. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, TaczAmmoBoxMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_LOCK = register("sentry_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_TRANSFER = register("sentry_transfer");
    public static final DeferredHolder<SoundEvent, SoundEvent> SENTRY_UNLOCK = register("sentry_unlock");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID, name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
''')

write("registry/ModAttributes.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.entity.SentryAnchorEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/** Default attributes must be registered through this event, not in the constructor. */
@EventBusSubscriber(modid = TaczAmmoBoxMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModAttributes {
    private ModAttributes() {
    }

    @SubscribeEvent
    public static void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SENTRY_ANCHOR.get(), SentryAnchorEntity.createAttributes().build());
    }
}
''')

write("registry/ModBlocks.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlock;
import com.taczammobox.entity.SentryVariant;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredBlock<Block> SENTRY_FRIENDLY = registerSentry("sentry_friendly", SentryVariant.FRIENDLY);
    public static final DeferredBlock<Block> SENTRY_NEUTRAL = registerSentry("sentry_neutral", SentryVariant.NEUTRAL);
    public static final DeferredBlock<Block> SENTRY_HOSTILE = registerSentry("sentry_hostile", SentryVariant.HOSTILE);

    private ModBlocks() {
    }

    private static DeferredBlock<Block> registerSentry(String name, SentryVariant variant) {
        return BLOCKS.register(name, () -> new SentryBlock(variant, BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
''')

write("registry/ModItems.java", '''package com.taczammobox.registry;

import com.taczammobox.TaczAmmoBoxMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TaczAmmoBoxMod.MOD_ID);

    public static final DeferredItem<?> SENTRY_FRIENDLY =
            ITEMS.registerSimpleBlockItem("sentry_friendly", ModBlocks.SENTRY_FRIENDLY);
    public static final DeferredItem<?> SENTRY_NEUTRAL =
            ITEMS.registerSimpleBlockItem("sentry_neutral", ModBlocks.SENTRY_NEUTRAL);
    public static final DeferredItem<?> SENTRY_HOSTILE =
            ITEMS.registerSimpleBlockItem("sentry_hostile", ModBlocks.SENTRY_HOSTILE);

    private ModItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
''')

# main class: register the new pieces
write("TaczAmmoBoxMod.java", '''package com.taczammobox;

import com.mojang.logging.LogUtils;
import com.taczammobox.registry.ModAttributes;
import com.taczammobox.registry.ModBlockEntities;
import com.taczammobox.registry.ModBlocks;
import com.taczammobox.registry.ModCreativeTabs;
import com.taczammobox.registry.ModEntities;
import com.taczammobox.registry.ModItems;
import com.taczammobox.registry.ModMenus;
import com.taczammobox.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(TaczAmmoBoxMod.MOD_ID)
public class TaczAmmoBoxMod {
    public static final String MOD_ID = "taczammobox";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TaczAmmoBoxMod(IEventBus modBus, ModContainer container) {
        LOGGER.info("[taczammobox] loading on 1.21.1 / NeoForge");
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModBlockEntities.register(modBus);
        ModEntities.register(modBus);
        ModMenus.register(modBus);
        ModSounds.register(modBus);
        ModCreativeTabs.register(modBus);
        com.taczammobox.config.SentryConfig.load();
    }
}
''')

print("ported block, menu, registries")
