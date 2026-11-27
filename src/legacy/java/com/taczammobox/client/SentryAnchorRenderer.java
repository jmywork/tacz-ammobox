package com.taczammobox.client;

import com.taczammobox.entity.SentryAnchorEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The anchor is invisible; it only exists so TACZ can attach gun sounds to it. */
public class SentryAnchorRenderer extends EntityRenderer<SentryAnchorEntity> {

    public SentryAnchorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SentryAnchorEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
