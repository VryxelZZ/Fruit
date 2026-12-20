package com.mochi.v2.client.render;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.network.VfxEventPayload;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * Trung tâm vẽ tất cả hiệu ứng Hybrid 3D Procedural VFX phía Client trong WorldRenderEvents.END_MAIN.
 * Mọi chuyển động đều được nội suy mượt theo tickDelta.
 */
public final class MochiVfxRenderer {
    private MochiVfxRenderer() {}

    public static void renderAll(WorldRenderContext ctx) {
        if (ClientMochiState.ACTIVE_VFX.isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        float tickDelta = client.getRenderTickCounter().getTickProgress(false);
        Vec3d cam = ctx.worldState().cameraRenderState.pos;
        MatrixStack matrices = ctx.matrices();
        VertexConsumerProvider consumers = ctx.consumers();
        if (consumers == null) return;

        VertexConsumer vc = consumers.getBuffer(RenderLayers.debugQuads());

        for (ClientMochiState.ActiveVfx active : ClientMochiState.ACTIVE_VFX) {
            VfxEventPayload p = active.payload;
            float t = active.progress(tickDelta);
            int fadeAlpha = (int) (255 * (1.0f - Math.pow(t, 2.2)));

            matrices.push();
            matrices.translate(p.x() - cam.x, p.y() - cam.y, p.z() - cam.z);

            switch (p.type()) {
                case VfxEventPayload.VFX_M1_DONUT_PUNCH -> renderDonutPunch(vc, matrices, p, t, fadeAlpha);
                case VfxEventPayload.VFX_Z_CHARGE_ORB -> renderZChargeOrb(vc, matrices, p, active.ageTicks + tickDelta);
                case VfxEventPayload.VFX_Z_EXPLOSION -> renderZExplosion(vc, matrices, p.scale(), t, fadeAlpha);
                case VfxEventPayload.VFX_X_PASTRY_WAVE -> renderXPastryWave(vc, matrices, p.scale(), t, fadeAlpha);
                case VfxEventPayload.VFX_X_MOCHI_SPIKES -> renderXMochiSpikes(vc, matrices, p.scale(), t, fadeAlpha);
                case VfxEventPayload.VFX_C_TETHER -> renderCTether(vc, matrices, p, fadeAlpha);
                case VfxEventPayload.VFX_C_CYCLONE -> renderCCyclone(vc, matrices, p.scale(), t, active.ageTicks + tickDelta);
                case VfxEventPayload.VFX_C_SLAM_IMPACT -> renderCSlamImpact(vc, matrices, p.scale(), t, fadeAlpha);
                case VfxEventPayload.VFX_V_DOME_DONUT -> renderVDomeDonut(vc, matrices, p, t, fadeAlpha);
                case VfxEventPayload.VFX_V_FIST_STRIKE -> renderDonutPunch(vc, matrices, p, t, fadeAlpha);
                case VfxEventPayload.VFX_V_GROUND_SHOCK -> renderGroundShock(vc, matrices, p.scale(), t, fadeAlpha);
                case VfxEventPayload.VFX_F_WATER_WAKE -> renderWaterWake(vc, matrices, p, t, fadeAlpha);
                case VfxEventPayload.VFX_F_GROUND_DRIFT -> renderGroundDrift(vc, matrices, p, t, fadeAlpha);
                case VfxEventPayload.VFX_ELEMENTAL_DODGE -> renderDodgeFlash(vc, matrices, p.scale(), t, fadeAlpha);
                default -> {}
            }
            matrices.pop();
        }
    }

    /** Vẽ 1 vòng Donut 3D + Cánh tay Haki phóng xuyên qua lỗ donut hướng tới mục tiêu. */
    private static void renderDonutPunch(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, float t, int alpha) {
        Vec3d dir = new Vec3d(p.tx() - p.x(), p.ty() - p.y(), p.tz() - p.z());
        float fullLen = (float) dir.length();
        if (fullLen < 0.05f) return;
        dir = dir.normalize();

        // Xoay trục +Z cục bộ hướng thẳng về mục tiêu
        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) -Math.asin(MathHelper.clamp(dir.y, -1.0, 1.0));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitch));

        // 1. Vòng Donut mochi trắng mượt nở ra rồi thu nhỏ
        float donutScale = p.scale() * (t < 0.2f ? (t / 0.2f) : (1.0f - (t - 0.2f) * 0.4f));
        OrganicTorusMesh.render(vc, matrices.peek(), 0.92f * donutScale, 0.32f * donutScale, 20, 12, alpha);

        // 2. Cánh tay nắm đấm Haki phóng ra nhanh rồi rút về
        float ext = (t < 0.32f) ? (t / 0.32f) : Math.max(0f, 1.0f - (t - 0.32f) / 0.68f);
        float easedLen = fullLen * (1.0f - (float) Math.pow(1.0f - ext, 2.4));
        HakiFistMesh.render(vc, matrices.peek(), easedLen, 0.42f * p.scale(), alpha);
    }

    /** [Z] Khi giữ tụ lực (theo ảnh mẫu): Khối bột mochi trắng bầu dục khổng lồ + nắm đấm Haki đen viền hào quang vàng chói! */
    private static void renderZChargeOrb(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, float time) {
        Vec3d dir = new Vec3d(p.tx(), p.ty(), p.tz());
        if (dir.lengthSquared() < 1e-4) dir = new Vec3d(0, 0, 1);
        dir = dir.normalize();
        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) -Math.asin(MathHelper.clamp(dir.y, -1.0, 1.0));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitch));

        float s = p.scale() * (0.95f + 0.05f * MathHelper.sin(time * 0.9f));
        int white = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, 250);
        int shade = ProceduralMeshHelper.shadeColor(0xE6ECF8, 1.0f, 240);
        int hakiDark = ProceduralMeshHelper.shadeColor(0x2A2606, 1.0f, 255);
        int goldRim = ProceduralMeshHelper.shadeColor(0xFFEE33, 1.0f, 235);
        int spec = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, 245);

        // 1. Thân bầu dục bột mochi trắng khổng lồ phía trước bàn tay
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), -0.25f * s, 0.65f * s, shade, 0.9f * s, 1.48f * s, white, 18);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0.9f * s, 1.48f * s, white, 2.35f * s, 1.42f * s, white, 18);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 2.35f * s, 1.42f * s, white, 2.95f * s, 0.85f * s, shade, 18);

        // 2. Các ngọn lửa/hào quang vàng nhọn bám ngược lại vào khối bột trắng
        for (int i = 0; i < 8; i++) {
            float deg = i * 45f;
            matrices.push();
            matrices.translate(0f, 0f, 2.65f * s);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(deg));
            matrices.translate(0.95f * s, 0f, 0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-115f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.24f * s, 0.95f * s, goldRim, 0xCCFFEE33);
            matrices.pop();
        }

        // 3. Nắm đấm Haki đen-vàng bóng loáng vươn ra ở đầu trước kèm dải phản sáng trắng
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 2.75f * s, 0.78f * s, hakiDark, 3.65f * s, 0.92f * s, hakiDark, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 3.65f * s, 0.92f * s, hakiDark, 4.18f * s, 0.62f * s, goldRim, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 2.9f * s, 0.32f * s, spec, 3.85f * s, 0.22f * s, spec, 10);
    }

    /** Nổ cầu lửa 3D vàng-cam-đỏ kết hợp vòng khói bột trắng khi [Z] chạm đích. */
    private static void renderZExplosion(VertexConsumer vc, MatrixStack matrices, float radius, float t, int alpha) {
        float r = radius * (0.35f + 0.85f * t);
        int core = ProceduralMeshHelper.shadeColor(0xFFE066, 1.0f, alpha);
        int mid = ProceduralMeshHelper.shadeColor(0xFF7B29, 1.0f, (int) (alpha * 0.85f));
        int outer = ProceduralMeshHelper.shadeColor(0xD62828, 1.0f, (int) (alpha * 0.55f));
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.1f, r, 0.15f, core, outer, 20);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        OrganicTorusMesh.render(vc, matrices.peek(), r * 0.65f, r * 0.22f, 18, 10, (int) (alpha * 0.8f));
        matrices.pop();
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.55f, r * 1.15f, 0.3f, mid, outer, 18);
    }

    /** Hồ bột mochi trắng lan rộng + vòm sóng bột của chiêu [X] nhịp 1. */
    private static void renderXPastryWave(VertexConsumer vc, MatrixStack matrices, float radius, float t, int alpha) {
        float r = radius * Math.min(1f, t * 2.5f);
        int white = ProceduralMeshHelper.shadeColor(0xF7F8FC, 1.0f, alpha);
        int cream = ProceduralMeshHelper.shadeColor(0xDCE3F2, 1.0f, (int) (alpha * 0.7f));
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), 0.2f, r, 0.08f, white, cream, 24);
        matrices.push();
        matrices.translate(0, 0.6f * (float) Math.sin(t * Math.PI), 0);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        OrganicTorusMesh.render(vc, matrices.peek(), r * 0.72f, 0.42f, 20, 10, (int) (alpha * 0.9f));
        matrices.pop();
    }

    /** [X] Cột bột mochi trắng khổng lồ phân nhánh gai đầu đen-đỏ Haki (theo ảnh mẫu). */
    private static void renderXMochiSpikes(VertexConsumer vc, MatrixStack matrices, float radius, float t, int alpha) {
        float rise = (t < 0.2f) ? (t / 0.2f) : Math.max(0f, 1.0f - (t - 0.2f) * 0.72f);
        int white = ProceduralMeshHelper.shadeColor(0xF8F9FD, 1.0f, alpha);
        int shade = ProceduralMeshHelper.shadeColor(0xD4DCEB, 1.0f, alpha);
        int hakiTip = ProceduralMeshHelper.shadeColor(0x140A0D, 1.0f, alpha);
        int hakiEdge = ProceduralMeshHelper.shadeColor(0x3B151B, 1.0f, alpha);

        // 1. Hồ bột trắng phẳng dưới chân
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), 0.1f, radius * 0.95f, 0.08f, white, 0x00FFFFFF, 24);

        // 2. Thân cột bột trắng trung tâm vươn thẳng lên trời
        float mainH = 9.2f * rise;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0f, 1.95f, shade, mainH * 0.42f, 1.42f, white, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), mainH * 0.42f, 1.42f, white, mainH * 0.76f, 0.68f, white, 14);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), mainH * 0.76f, 0.68f, hakiEdge, mainH, 0.04f, hakiTip, 12);
        matrices.pop();

        // 3. 5 nhánh gai bột trắng cong phân nhánh ra hai bên với chóp đầu bọc Haki đen-đỏ sắc nhọn
        float[][] branches = {
                { 0.0f, 1.6f, 22f, 5.4f },
                { 72f,  2.3f, 26f, 6.1f },
                { 144f, 1.3f, 19f, 4.6f },
                { 216f, 2.8f, 24f, 5.8f },
                { 288f, 1.9f, 28f, 5.1f }
        };
        for (float[] b : branches) {
            float bh = b[3] * rise;
            matrices.push();
            matrices.translate(0f, b[1] * rise, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(b[0]));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(b[2]));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
            ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0f, 0.62f, white, bh * 0.68f, 0.28f, white, 12);
            ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), bh * 0.68f, 0.28f, hakiEdge, bh, 0.03f, hakiTip, 10);
            matrices.pop();
        }
    }

    /** [C] Sợi dây bột mochi trắng UỐN CONG nối tới QUẢ CẦU GAI XANH DƯƠNG HAKI KHỔNG LỒ (theo ảnh mẫu). */
    private static void renderCTether(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, int alpha) {
        Vec3d dir = new Vec3d(p.tx() - p.x(), p.ty() - p.y(), p.tz() - p.z());
        float len = (float) dir.length();
        if (len < 0.1f) return;
        dir = dir.normalize();
        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) -Math.asin(MathHelper.clamp(dir.y, -1.0, 1.0));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitch));

        int ropeWhite = ProceduralMeshHelper.shadeColor(0xF8F9FD, 1.0f, alpha);
        int blueDark = ProceduralMeshHelper.shadeColor(0x0B2EC9, 1.0f, alpha);
        int blueBright = ProceduralMeshHelper.shadeColor(0x1E5BFF, 1.0f, alpha);
        int spec = ProceduralMeshHelper.shadeColor(0xD8EAFF, 1.0f, alpha);

        // 1. Sợi dây bột mochi trắng uốn cong mượt (4 đoạn)
        int segs = 4;
        for (int i = 0; i < segs; i++) {
            float f0 = i / (float) segs;
            float f1 = (i + 1) / (float) segs;
            float curve0 = MathHelper.sin(f0 * (float) Math.PI) * 0.55f;
            float curve1 = MathHelper.sin(f1 * (float) Math.PI) * 0.55f;
            float z0 = len * f0, z1 = len * f1;
            matrices.push();
            matrices.translate(curve0, 0f, z0);
            ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0f, 0.34f, ropeWhite, (z1 - z0) + 0.08f, 0.42f, ropeWhite, 12);
            matrices.pop();
        }

        // 2. Quả cầu gai xanh dương Haki khổng lồ ở đầu dây (nơi cuốn mục tiêu)
        matrices.push();
        matrices.translate(0f, 0f, len);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), -1.1f, 0.42f, ropeWhite, -0.35f, 1.38f, blueBright, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), -0.35f, 1.38f, blueBright, 0.75f, 1.42f, blueDark, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0.75f, 1.42f, blueDark, 1.25f, 0.48f, ropeWhite, 16);
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), -0.2f, 0.55f, spec, 0.55f, 0.32f, spec, 10);

        // Các gai nhọn màu xanh dương đâm quanh quả cầu
        for (int i = 0; i < 8; i++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(i * 45f));
            matrices.translate(1.22f, 0f, 0.15f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-90f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.28f, 0.85f, blueDark, blueBright);
            matrices.pop();
        }
        matrices.pop();
    }

    /** Nhiều lớp vòng lốc xoáy gió 3D đồng tâm + vòng cam ngoài cùng sát đất ([C] pha 3 - theo ảnh mẫu). */
    private static void renderCCyclone(VertexConsumer vc, MatrixStack matrices, float maxR, float t, float time) {
        int alpha = (int) (200 * (1.0f - Math.max(0f, (t - 0.8f) * 5f)));
        int orangeRing = ProceduralMeshHelper.shadeColor(0xFF6B1A, 1.0f, alpha);
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), maxR * 1.18f, maxR * 1.32f, 0.08f, orangeRing, 0x00FF6B1A, 32);
        int layers = 6;
        for (int i = 0; i < layers; i++) {
            float y = 0.25f + i * 0.72f;
            float r = maxR * (0.55f + i * 0.16f);
            int col = (i % 3 == 0)
                    ? ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, alpha)
                    : (i % 3 == 1)
                    ? ProceduralMeshHelper.shadeColor(0xFFF3C4, 1.0f, (int) (alpha * 0.78f))
                    : ProceduralMeshHelper.shadeColor(0xB8C2D1, 1.0f, (int) (alpha * 0.65f));
            int fade = col & 0x00FFFFFF;
            matrices.push();
            matrices.translate(0, y, 0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation(time * (0.45f + i * 0.08f)));
            ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.68f, r, 0f, col, fade, 24);
            matrices.pop();
        }
    }

    /** Sóng xung kích khổng lồ đen-trắng-vàng + 16 tia sét Haki tỏa hướng tâm ([C] pha 5). */
    private static void renderCSlamImpact(VertexConsumer vc, MatrixStack matrices, float maxR, float t, int alpha) {
        float r = maxR * (0.25f + 1.15f * t);
        int black = ProceduralMeshHelper.shadeColor(0x0A0E17, 1.0f, alpha);
        int white = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, alpha);
        int gold = ProceduralMeshHelper.shadeColor(0xFFE066, 1.0f, (int) (alpha * 0.9f));

        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.55f, r, 0.12f, black, white, 28);
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.2f, r * 0.65f, 0.18f, gold, black, 24);

        // 16 tia sét Haki màu đen viền trắng/vàng tỏa hướng tâm
        int bolts = 16;
        for (int i = 0; i < bolts; i++) {
            double ang = i * (Math.PI * 2.0 / bolts);
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) ang));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-62f - (i % 3) * 8f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.24f, r * 1.15f, black, white);
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.12f, r * 1.28f, gold, white);
            matrices.pop();
        }
    }

    /** Mái vòm Donut mochi khổng lồ quay mặt lỗ chĩa xuống tâm ([V] pha 1). */
    private static void renderVDomeDonut(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, float t, int alpha) {
        Vec3d dir = new Vec3d(p.tx() - p.x(), p.ty() - p.y(), p.tz() - p.z()).normalize();
        float yaw = (float) Math.atan2(dir.x, dir.z);
        float pitch = (float) -Math.asin(MathHelper.clamp(dir.y, -1.0, 1.0));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitch));
        float pop = (t < 0.15f) ? (t / 0.15f) : (1.0f + Math.max(0f, (t - 0.75f)) * 0.8f);
        OrganicTorusMesh.render(vc, matrices.peek(), 1.15f * p.scale() * pop, 0.36f * p.scale(), 20, 12, alpha);
    }

    /** Vòng sóng áp lực trắng bẹt sát mặt đất. */
    private static void renderGroundShock(VertexConsumer vc, MatrixStack matrices, float maxR, float t, int alpha) {
        float r = maxR * (0.2f + t);
        int white = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, alpha);
        int fade = 0x00FFFFFF;
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.55f, r, 0.08f, white, fade, 24);
    }

    /** Dải sóng bọt trắng rẽ nước 2 bên cho chiêu [F]. */
    private static void renderWaterWake(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, float t, int alpha) {
        float yaw = (float) Math.atan2(p.tx(), p.tz());
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        int foam = ProceduralMeshHelper.shadeColor(0xF0F9FF, 1.0f, alpha);
        int fade = 0x00B8DCFF;
        float spread = 0.75f + t * 1.6f;
        ProceduralMeshHelper.quad(vc, matrices.peek(),
                -0.65f, 0.08f, 0f, foam,
                -spread, 0.25f, -2.1f, fade,
                -spread * 0.6f, 0.05f, -2.4f, fade,
                -0.2f, 0.05f, 0f, foam);
        ProceduralMeshHelper.quad(vc, matrices.peek(),
                0.2f, 0.05f, 0f, foam,
                spread * 0.6f, 0.05f, -2.4f, fade,
                spread, 0.25f, -2.1f, fade,
                0.65f, 0.08f, 0f, foam);
    }

    /** Vệt gió & sóng khói tốc độ nhiều lớp trên mặt đất/vách tường cho chiêu [F]. */
    private static void renderGroundDrift(VertexConsumer vc, MatrixStack matrices, VfxEventPayload p, float t, int alpha) {
        float yaw = (float) Math.atan2(p.tx(), p.tz());
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));
        float r = p.scale() * (0.65f + t * 0.85f);
        int white = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, (int) (alpha * 0.85f));
        int gold = ProceduralMeshHelper.shadeColor(0xFFE066, 1.0f, (int) (alpha * 0.6f));
        int fade = 0x00FFFFFF;
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.45f, r * 1.15f, 0.08f, white, fade, 20);
        ProceduralMeshHelper.flatRingXZ(vc, matrices.peek(), r * 0.25f, r * 0.85f, 0.16f, gold, fade, 16);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        OrganicTorusMesh.render(vc, matrices.peek(), r * 0.72f, 0.18f, 16, 8, (int) (alpha * 0.72f));
    }

    /** Lớp chớp bột mochi trắng biến dạng khi Elemental Reflex tự né đòn. */
    private static void renderDodgeFlash(VertexConsumer vc, MatrixStack matrices, float scale, float t, int alpha) {
        float r = scale * (0.6f + t * 0.9f);
        OrganicTorusMesh.render(vc, matrices.peek(), r, 0.22f, 16, 8, alpha);
    }
}
