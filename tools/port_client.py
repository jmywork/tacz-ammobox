import pathlib
import re

NL = chr(10)
wt = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
legacy = wt / "src" / "legacy" / "java" / "com" / "taczammobox" / "client"
target = wt / "src" / "main" / "java" / "com" / "taczammobox" / "client"

files = [
    "SentryRenderConfig.java",
    "SentryAnchorRenderer.java",
    "SentryGeometry.java",
    "model/SentryModel.java",
    "SentryBlockRenderer.java",
    "SentryItemRenderer.java",
    "SentryItemClient.java",
    "SentryScreen.java",
]

replacements = [
    ("new ResourceLocation(TaczAmmoBoxMod.MOD_ID,", "ResourceLocation.fromNamespaceAndPath(TaczAmmoBoxMod.MOD_ID,"),
    ("new ResourceLocation(", "ResourceLocation.parse("),
    ("net.minecraftforge.api.distmarker", "net.neoforged.api.distmarker"),
    ("net.minecraftforge.client", "net.neoforged.neoforge.client"),
    ("net.minecraftforge.fml.loading.FMLPaths", "net.neoforged.fml.loading.FMLPaths"),
    ("net.minecraftforge.eventbus.api", "net.neoforged.bus.api"),
    ("net.minecraftforge.fml.common.Mod", "net.neoforged.fml.common.Mod"),
]

for rel in files:
    src = legacy / rel
    if not src.exists():
        print("missing:", rel)
        continue
    text = src.read_text(encoding="utf-8")
    for old, new in replacements:
        text = text.replace(old, new)

    # 1.21 dropped the per-channel colour arguments of the model render
    text = text.replace(
        "public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, "
        "int packedOverlay, float red, float green, float blue, float alpha) {",
        "public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, "
        "int packedOverlay, int color) {")
    text = text.replace(
        "this.model.renderToBuffer(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);",
        "this.model.renderToBuffer(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY, -1);")

    dst = target / rel
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(text, encoding="utf-8", newline=NL)
    print("ported", rel)
