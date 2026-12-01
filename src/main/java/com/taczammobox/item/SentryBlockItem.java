package com.taczammobox.item;

import com.taczammobox.entity.SentryVariant;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import java.util.function.Consumer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;


/** Places one turret variant; the block itself already knows which one it is. */
public class SentryBlockItem extends BlockItem {
    private final SentryVariant variant;

    public SentryBlockItem(Block block, SentryVariant variant, Item.Properties properties) {
        super(block, properties);
        this.variant = variant;
    }

    public SentryVariant variant() {
        return this.variant;
    }

    @Override
    public void initializeClient(java.util.function.Consumer<IClientItemExtensions> consumer) {
        com.taczammobox.client.SentryItemClient.init(consumer);
    }
}
