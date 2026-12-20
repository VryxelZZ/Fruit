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
                case VfxEventPayload.VFX_Z_CHARGE_ORB -> renderZChargeOrb(vc, matrices, p.scale(), active.ageTicks + tickDelta);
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

    /** Cầu bột mochi trắng nửa trong suốt gợn sóng quanh tay phải khi giữ Z. */
    private static void renderZChargeOrb(VertexConsumer vc, MatrixStack matrices, float scale, float time) {
        float pulse = scale * (0.92f + 0.08f * MathHelper.sin(time * 0.8f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(time * 0.22f));
        OrganicTorusMesh.render(vc, matrices.peek(), 0.45f * pulse, 0.36f * pulse, 16, 10, 210);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        OrganicTorusMesh.render(vc, matrices.peek(), 0.42f * pulse, 0.26f * pulse, 14, 10, 170);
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

    /** Hàng loạt cột/gai bột mochi trắng sắc nhọn đâm tua tủa lên trời ([X] nhịp 2). */
    private static void renderXMochiSpikes(VertexConsumer vc, MatrixStack matrices, float radius, float t, int alpha) {
        float rise = (t < 0.25f) ? (t / 0.25f) : (1.0f - (t - 0.25f) * 0.8f);
        int baseCol = ProceduralMeshHelper.shadeColor(0xC9D3E6, 1.0f, alpha);
        int tipCol = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, alpha);
        int count = 12;
        for (int i = 0; i < count; i++) {
            double ang = i * (Math.PI * 2.0 / count);
            float dist = radius * (0.45f + (i % 3) * 0.22f);
            float h = (3.5f + (i % 3) * 1.6f) * rise;
            matrices.push();
            matrices.translate((float) Math.cos(ang) * dist, 0f, (float) Math.sin(ang) * dist);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -ang));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((i % 2 == 0) ? -14f : 14f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.55f, h, baseCol, tipCol);
            matrices.pop();
        }
    }

    /** Sợi dây bột mochi trắng dẻo nối giữa Caster và Target ([C] pha 2-4). */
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
        ProceduralMeshHelper.taperedCylinderZ(vc, matrices.peek(), 0f, 0.28f, ropeWhite, len, 0.34f, ropeWhite, 10);
    }

    /** Nhiều lớp vòng lốc xoáy gió 3D đồng tâm trắng - vàng kem - xám trong suốt ([C] pha 3). */
    private static void renderCCyclone(VertexConsumer vc, MatrixStack matrices, float maxR, float t, float time) {
        int layers = 6;
        int alpha = (int) (185 * (1.0f - Math.max(0f, (t - 0.8f) * 5f)));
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
