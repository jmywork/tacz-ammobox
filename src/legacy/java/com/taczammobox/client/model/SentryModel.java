package com.taczammobox.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.taczammobox.TaczAmmoBoxMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

public class SentryModel extends EntityModel<net.minecraft.world.entity.Entity> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(TaczAmmoBoxMod.MOD_ID, "neutral"), "main");
	private final ModelPart leg;
	private final ModelPart leg_0_yaw;
	private final ModelPart leg_0_lean;
	private final ModelPart leg_1_yaw;
	private final ModelPart leg_1_lean;
	private final ModelPart leg_2_yaw;
	private final ModelPart leg_2_lean;
	private final ModelPart xzyt;
	private final ModelPart shell;
	private final ModelPart qzj;
	private final ModelPart hub_plate_0;
	private final ModelPart hub_plate_1;
	private final ModelPart hub_plate_2;

	public SentryModel(ModelPart root) {
		this.leg = root.getChild("leg");
		this.leg_0_yaw = this.leg.getChild("leg_0_yaw");
		this.leg_0_lean = this.leg_0_yaw.getChild("leg_0_lean");
		this.leg_1_yaw = this.leg.getChild("leg_1_yaw");
		this.leg_1_lean = this.leg_1_yaw.getChild("leg_1_lean");
		this.leg_2_yaw = this.leg.getChild("leg_2_yaw");
		this.leg_2_lean = this.leg_2_yaw.getChild("leg_2_lean");
		this.xzyt = root.getChild("xzyt");
		this.shell = this.xzyt.getChild("shell");
		this.qzj = this.xzyt.getChild("qzj");
		this.hub_plate_0 = this.xzyt.getChild("hub_plate_0");
		this.hub_plate_1 = this.xzyt.getChild("hub_plate_1");
		this.hub_plate_2 = this.xzyt.getChild("hub_plate_2");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition leg = partdefinition.addOrReplaceChild("leg", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition leg_0_yaw = leg.addOrReplaceChild("leg_0_yaw", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -18.02F, 0.0F, 0.0F, -1.5708F, 0.0F));

		PartDefinition leg_0_lean = leg_0_yaw.addOrReplaceChild("leg_0_lean", CubeListBuilder.create().texOffs(0, 24).addBox(-1.0F, -0.0035F, -1.0F, 2.0F, 19.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3787F));

		PartDefinition leg_1_yaw = leg.addOrReplaceChild("leg_1_yaw", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -18.02F, 0.0F, 0.0F, -3.6652F, 0.0F));

		PartDefinition leg_1_lean = leg_1_yaw.addOrReplaceChild("leg_1_lean", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, -0.0035F, -1.0F, 2.0F, 19.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3787F));

		PartDefinition leg_2_yaw = leg.addOrReplaceChild("leg_2_yaw", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -18.02F, 0.0F, 0.0F, -5.7596F, 0.0F));

		PartDefinition leg_2_lean = leg_2_yaw.addOrReplaceChild("leg_2_lean", CubeListBuilder.create().texOffs(8, 24).addBox(-1.0F, -0.0035F, -1.0F, 2.0F, 19.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3787F));

		PartDefinition xzyt = partdefinition.addOrReplaceChild("xzyt", CubeListBuilder.create(), PartPose.offset(0.0F, 5.98F, 0.0F));

		PartDefinition shell = xzyt.addOrReplaceChild("shell", CubeListBuilder.create().texOffs(34, 20).addBox(-1.1508F, -6.0927F, 4.02F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(16, 24).addBox(-2.0F, -5.6727F, 2.3668F, 4.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(32, 9).addBox(-2.0F, -10.2227F, -1.6782F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(24, 21).addBox(-1.8F, -9.6727F, -1.2F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(24, 34).addBox(0.6F, -4.4671F, 3.1557F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(34, 27).addBox(-1.0F, -2.0F, 2.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.3073F, 0.0F));

		PartDefinition post1_r1 = shell.addOrReplaceChild("post1_r1", CubeListBuilder.create().texOffs(16, 34).addBox(-0.1508F, -7.7388F, -0.9263F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, 4.6161F, 0.7F, -0.6109F, 0.0F, 0.0F));

		PartDefinition post4_r1 = shell.addOrReplaceChild("post4_r1", CubeListBuilder.create().texOffs(32, 0).addBox(-0.1508F, -7.7388F, -0.9263F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -9.2639F, -4.5737F, -1.5708F, 0.0F, 0.0F));

		PartDefinition post3_r1 = shell.addOrReplaceChild("post3_r1", CubeListBuilder.create().texOffs(32, 13).addBox(-0.1508F, -7.7388F, -0.9263F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, -3.2239F, 6.7163F, 0.6109F, 0.0F, 0.0F));

		PartDefinition qzj = xzyt.addOrReplaceChild("qzj", CubeListBuilder.create().texOffs(41, 32).addBox(-0.5F, -0.8273F, -5.0F, 1.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(32, 35).addBox(-0.5F, -1.8273F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(36, 35).addBox(-0.5F, -1.8273F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -3.48F, 2.0F));

		PartDefinition hub_plate_0 = xzyt.addOrReplaceChild("hub_plate_0", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -1.3F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition hub_plate_1 = xzyt.addOrReplaceChild("hub_plate_1", CubeListBuilder.create().texOffs(0, 8).addBox(-3.0F, -1.3F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));

		PartDefinition hub_plate_2 = xzyt.addOrReplaceChild("hub_plate_2", CubeListBuilder.create().texOffs(0, 16).addBox(-3.0F, -1.3F, -3.0F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(net.minecraft.world.entity.Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		xzyt.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	public ModelPart leg() {
		return this.leg;
	}

	public ModelPart gimbal() {
		return this.xzyt;
	}

	public ModelPart gunMount() {
		return this.qzj;
	}
}
