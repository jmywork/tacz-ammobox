import pathlib

NL = chr(10)
root = pathlib.Path(r"D:\WorksTable\tacz-ammobox-1.21.1")
java = root / "src" / "main" / "java" / "com" / "taczammobox"

# ---------------------------------------------------------------- TechTheme
theme = java / "client" / "ui" / "TechTheme.java"
legacy_theme = root / "src" / "legacy" / "java" / "com" / "taczammobox" / "client" / "ui" / "TechTheme.java"
theme.parent.mkdir(parents=True, exist_ok=True)
theme.write_text(legacy_theme.read_text(encoding="utf-8"), encoding="utf-8", newline=NL)
print("TechTheme ported")

# ---------------------------------------------------------------- SentryGeometry
geometry = java / "client" / "SentryGeometry.java"
geometry.write_text('''package com.taczammobox.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-group vertex cache for the sentry model.
 *
 * <p>Baking each bone group once with an identity pose caches the vertex stream, so each
 * frame only needs a matrix transform instead of walking the model cubes again.</p>
 */
public final class SentryGeometry {
    /** One captured vertex: 3 pos + 4 colour + 2 uv + 3 normal + 1 light + 1 overlay. */
    private static final int STRIDE = 14;
    private static final int OFF_POS = 0;
    private static final int OFF_COLOR = 3;
    private static final int OFF_UV = 7;
    private static final int OFF_NORMAL = 9;
    private static final int OFF_LIGHT = 12;
    private static final int OFF_OVERLAY = 13;

    private final List<float[]> groups = new ArrayList<>(3);
    private final List<float[]> pivots = new ArrayList<>(3);

    private SentryGeometry() {
    }

    /** Bakes {@code leg}, {@code gimbal} and {@code mount} (in that order). */
    public static SentryGeometry bake(ModelPart leg, ModelPart gimbal, ModelPart mount) {
        SentryGeometry geometry = new SentryGeometry();
        geometry.capture(leg);
        geometry.capture(gimbal);
        geometry.capture(mount);
        return geometry;
    }

    private void capture(ModelPart part) {
        float saveX = part.xRot;
        float saveY = part.yRot;
        float saveZ = part.zRot;
        part.xRot = 0.0F;
        part.yRot = 0.0F;
        part.zRot = 0.0F;
        Capture capture = new Capture();
        part.render(new PoseStack(), capture, 0, OverlayTexture.NO_OVERLAY);
        part.xRot = saveX;
        part.yRot = saveY;
        part.zRot = saveZ;
        // The renderer flips the Y axis, which inverts triangle winding. Reverse every
        // quad here so back-face culling still culls the correct side.
        this.groups.add(reverseQuads(capture.toArray()));
        this.pivots.add(new float[]{part.x, part.y, part.z});
    }

    /** Reverses each quad's vertex order (v0 v1 v2 v3 -> v0 v3 v2 v1). */
    private static float[] reverseQuads(float[] data) {
        int vertices = data.length / STRIDE;
        if (vertices < 4 || vertices % 4 != 0) {
            return data;
        }
        float[] out = new float[data.length];
        int[] order = {0, 3, 2, 1};
        for (int quad = 0; quad < vertices / 4; quad++) {
            int base = quad * 4;
            for (int i = 0; i < 4; i++) {
                System.arraycopy(data, (base + i) * STRIDE, out, (base + order[i]) * STRIDE, STRIDE);
            }
        }
        return out;
    }

    /** Pivot (in model pixels) of group 0 = leg, 1 = gimbal, 2 = gun mount. */
    public float[] pivot(int group) {
        return this.pivots.get(group);
    }

    /** Replays one group (0 = leg, 1 = gimbal, 2 = gun mount) with the given pose. */
    public void drawGroup(int group, PoseStack.Pose pose, VertexConsumer out, int packedLight, int packedOverlay) {
        float[] data = this.groups.get(group);
        Matrix4f matrix = pose.pose();
        Matrix3f normal = pose.normal();
        Vector3f scratch = new Vector3f();
        for (int i = 0; i < data.length; i += STRIDE) {
            matrix.transformPosition(data[i + OFF_POS], data[i + OFF_POS + 1], data[i + OFF_POS + 2], scratch);
            normal.transform(data[i + OFF_NORMAL], data[i + OFF_NORMAL + 1], data[i + OFF_NORMAL + 2], scratch.clone());
            out.addVertex(scratch.x, scratch.y, scratch.z);
            float nx = scratch.x;
            float ny = scratch.y;
            float nz = scratch.z;
            matrix.transformPosition(data[i + OFF_POS], data[i + OFF_POS + 1], data[i + OFF_POS + 2], scratch);
            out.setColor(toByte(data[i + OFF_COLOR]), toByte(data[i + OFF_COLOR + 1]),
                    toByte(data[i + OFF_COLOR + 2]), toByte(data[i + OFF_COLOR + 3]));
            out.setUv(data[i + OFF_UV], data[i + OFF_UV + 1]);
            out.setOverlay(packedOverlay);
            out.setLight(packedLight);
            out.setNormal(nx, ny, nz);
        }
    }

    private static int toByte(float value) {
        return Math.max(0, Math.min(255, Math.round(value * 255.0F)));
    }

    /** Collects what {@link ModelPart} writes, so it can be replayed later. */
    private static final class Capture implements VertexConsumer {
        private final List<Float> buffer = new ArrayList<>();
        private float x;
        private float y;
        private float z;
        private float r = 1.0F;
        private float g = 1.0F;
        private float b = 1.0F;
        private float a = 1.0F;
        private float u;
        private float v;
        private float nx;
        private float ny;
        private float nz = 1.0F;
        private int light = -1;
        private int overlay = -1;
        private boolean started;

        private float[] toArray() {
            float[] out = new float[this.buffer.size()];
            for (int i = 0; i < out.length; i++) {
                out[i] = this.buffer.get(i);
            }
            return out;
        }

        private void finishVertex() {
            this.buffer.add(this.x);
            this.buffer.add(this.y);
            this.buffer.add(this.z);
            this.buffer.add(this.r);
            this.buffer.add(this.g);
            this.buffer.add(this.b);
            this.buffer.add(this.a);
            this.buffer.add(this.u);
            this.buffer.add(this.v);
            this.buffer.add(this.nx);
            this.buffer.add(this.ny);
            this.buffer.add(this.nz);
            this.buffer.add((float) this.light);
            this.buffer.add((float) this.overlay);
            this.started = false;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.started = true;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.r = red / 255.0F;
            this.g = green / 255.0F;
            this.b = blue / 255.0F;
            this.a = alpha / 255.0F;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.u = u;
            this.v = v;
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.light = (u & 0xFFFF) | ((v & 0xFFFF) << 16);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.nx = x;
            this.ny = y;
            this.nz = z;
            return this;
        }

        @Override
        public VertexConsumer setOverlay(int overlay) {
            this.overlay = overlay;
            if (this.started) {
                finishVertex();
            }
            return this;
        }
    }
}
''', encoding="utf-8", newline=NL)
print("SentryGeometry rewritten for the 1.21 vertex API")
