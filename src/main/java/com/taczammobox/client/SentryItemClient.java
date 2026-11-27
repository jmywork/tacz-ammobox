package com.taczammobox.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/**
 * Client-only glue so the common item class never loads a client type on a
 * dedicated server.
 */
@OnlyIn(Dist.CLIENT)
public final class SentryItemClient {
    private static SentryItemRenderer renderer;

    private SentryItemClient() {
    }

    public static void init(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new SentryItemRenderer();
                }
                return renderer;
            }
        });
    }
}
