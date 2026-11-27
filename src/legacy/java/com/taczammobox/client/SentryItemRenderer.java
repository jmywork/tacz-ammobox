package com.taczammobox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.item.SentryBlockItem;
import com.taczammobox.client.model.SentryModel;
import com.taczammobox.entity.SentryVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/** Draws the turret model for the item form, the way TACZ draws its guns. */
public class SentryItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final Map<SentryVariant, ResourceLocation> TEXTURES = new EnumMap<>(SentryVariant.class);

    static {
        for (SentryVariant variant : SentryVariant.values()) {
            TEXTURES.put(variant, new ResourceLocation(TaczAmmoBoxMod.MOD_ID,
                    "textures/entity/" + variant.texture() + ".png"));
        }
    }

    private final SentryModel model;

    public SentryItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        this.model = new SentryModel(Minecraft.getInstance().getEntityModels().bakeLayer(SentryModel.LAYER));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                             MultiBufferSource buffers, int packedLight, int packedOverlay) {
        SentryVariant variant = stack.getItem() instanceof SentryBlockItem item
                ? item.variant() : SentryVariant.NEUTRAL;

        pose.pushPose();
        pose.translate(0.5D, 0.75D, 0.5D);
        pose.scale(1.0F, -1.0F, 1.0F);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90.0F));
        pose.scale(0.5F, 0.5F, 0.5F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES.get(variant)));
        this.model.renderToBuffer(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        pose.popPose();
    }
}
