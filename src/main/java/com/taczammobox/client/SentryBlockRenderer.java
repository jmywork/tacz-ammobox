package com.taczammobox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.taczammobox.TaczAmmoBoxMod;
import com.taczammobox.block.SentryBlock;
import com.taczammobox.block.SentryBlockEntity;
import com.taczammobox.client.model.SentryModel;
import com.taczammobox.entity.SentryVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/** Draws the turret on top of its block and turns the gimbal and gun mount. */
public class SentryBlockRenderer implements BlockEntityRenderer<SentryBlockEntity> {
    private static final Map<SentryVariant, ResourceLocation> TEXTURES = new EnumMap<>(SentryVariant.class);

    static {
        for (SentryVariant variant : SentryVariant.values()) {
            TEXTURES.put(variant, ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID,
                    "textures/entity/" + variant.texture() + ".png"));
        }
    }


    private final SentryModel model;
    @javax.annotation.Nullable
    private SentryGeometry geometry;

    public SentryBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new SentryModel(context.bakeLayer(SentryModel.LAYER));
    }

    @Override
    public void render(SentryBlockEntity turret, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        // A sentry inside a Sable sub-level sits at a far-away plot position; cull by
        // where it is actually rendered instead of that raw position.
        net.minecraft.world.phys.Vec3 visibleAt = com.taczammobox.compat.SableCompat.present()
                ? com.taczammobox.compat.SableClient.displayPos(turret, partialTick)
                : net.minecraft.world.phys.Vec3.atCenterOf(turret.getBlockPos());
        if (!SentryRenderConfig.isVisible(visibleAt.x, visibleAt.y, visibleAt.z)) {
            return;
        }
        pose.pushPose();
        // Entity-model space has Y pointing down with the feet at y=24 px. The
        // block's top face is world y=1, and 24 px above it is 1.5 blocks, so the
        // model origin goes to y=2.5 and the Y axis is flipped.
        pose.translate(0.5D, 1.5D, 0.5D);
        // Export space has Y growing downwards (feet at 24 px), so flip the axis
        // and the feet land on the block's top face at world y = 1.
        pose.scale(1.0F, -1.0F, 1.0F);

        float facing = turret.getBlockState().getValue(SentryBlock.FACING).toYRot();
        pose.mulPose(Axis.YP.rotationDegrees(270.0F - facing));

        float drawGimbal = turret.smoothGimbal(partialTick);
        float drawPitch = turret.smoothPitch(partialTick);
        float relative = Mth.wrapDegrees(drawGimbal - facing);
        this.model.gimbal().yRot = 0.0F;
        this.model.gunMount().zRot = 0.0F;

        // Geometry is baked once per bone group and replayed with just the bone
        // matrix, which skips the per-frame cube traversal entirely.
        if (this.geometry == null) {
            this.geometry = SentryGeometry.bake(this.model.leg(), this.model.gimbal(), this.model.gunMount());
        }
                // Opaque parts do not need the per-fragment alpha test of the cutout shader;
        // entitySolid is a plain opaque pass. Configurable in case a pack needs alpha.
        VertexConsumer buffer = buffers.getBuffer(com.taczammobox.config.SentryConfig.solidModel
                ? RenderType.entitySolid(TEXTURES.get(turret.variant()))
                : RenderType.entityCutout(TEXTURES.get(turret.variant())));
        this.geometry.drawGroup(0, pose.last(), buffer, packedLight, OverlayTexture.NO_OVERLAY);

        float[] gimbalPivot = this.geometry.pivot(1);
        pose.pushPose();
        pose.translate(gimbalPivot[0] / 16.0D, gimbalPivot[1] / 16.0D, gimbalPivot[2] / 16.0D);
        pose.mulPose(Axis.YP.rotationDegrees(-relative));
        pose.translate(-gimbalPivot[0] / 16.0D, -gimbalPivot[1] / 16.0D, -gimbalPivot[2] / 16.0D);
        this.geometry.drawGroup(1, pose.last(), buffer, packedLight, OverlayTexture.NO_OVERLAY);

        float[] mountPivot = this.geometry.pivot(2);
        pose.pushPose();
        pose.translate(mountPivot[0] / 16.0D, mountPivot[1] / 16.0D, mountPivot[2] / 16.0D);
        pose.mulPose(Axis.ZP.rotationDegrees(drawPitch));
        pose.translate(-mountPivot[0] / 16.0D, -mountPivot[1] / 16.0D, -mountPivot[2] / 16.0D);
        this.geometry.drawGroup(2, pose.last(), buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        pose.popPose();

        // Mounted gun: same transforms as the model, then out to the gun cradle.
        ItemStack gun = turret.getStackInSlot(0);
        // Same reason as the body check above: use the rendered position, not the
        // far-away plot position a sub-level block entity reports.
        boolean drawGun = !gun.isEmpty() && SentryRenderConfig.isGunVisible(
                visibleAt.x, visibleAt.y, visibleAt.z);
        if (drawGun) {
            pose.pushPose();
            // qzj pivot sits at about y=21.5 px, z=2 px in model space (Y is flipped here).
            pose.mulPose(Axis.YP.rotationDegrees(-relative));
            pose.translate(0.0D, 0.00D, -0.075D);
            // pitch applied after the attitude fix below
            pose.mulPose(Axis.ZP.rotationDegrees(drawPitch));
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            // The turret pose carries scale(1,-1,1) to flip the exported Y axis. That
            // negative determinant inverts triangle winding, so item models drawn in it
            // get their front faces culled (you see the far side instead). Flip X back
            // to restore a positive determinant for the gun only.
            pose.scale(0.55F, 0.55F, -0.55F);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(
                    gun, net.minecraft.world.item.ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY,
                    pose, buffers, turret.getLevel(), turret.hashCode());
            pose.popPose();
        }

        pose.popPose();
    }
}
