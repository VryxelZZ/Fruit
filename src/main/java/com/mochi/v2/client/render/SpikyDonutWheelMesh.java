package com.mochi.v2.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/**
 * Bánh xe Donut có gai đen (SpikyDonutWheelMesh).
 * Dùng chung cho cả chiêu [F] Scorching Donut và Pha 1 chiêu [C] Piercing Clothesline.
 * - Vòng donut trắng đặt dọc (trục X-Y quay theo hướng di chuyển)
 * - Gắn kín các gai nhọn hình chóp màu đen-xám hướng ra ngoài
 * - Lăn xoay mượt theo vận tốc thực (spinAngleRad)
 */
public final class SpikyDonutWheelMesh {
    private static final int SPIKE_BASE = 0xFF1A1E24;
    private static final int SPIKE_TIP = 0xFF525A66;

    private SpikyDonutWheelMesh() {}

    public static void render(VertexConsumer vc, MatrixStack matrices, float spinAngleRad, float scale) {
        matrices.push();
        matrices.scale(scale, scale, scale);
        // Xoay đứng bánh xe dọc theo hướng nhìn người chơi rồi lăn theo trục ngang
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(spinAngleRad));

        // 1. Thân bánh xe donut trắng mượt
        OrganicTorusMesh.render(vc, matrices.peek(), 0.78f, 0.34f, 18, 12, 255);

        // 2. Gắn kín 12 hàng gai nhọn hình chóp màu đen-xám quanh vành bánh xe
        int spikeRings = 12;
        for (int i = 0; i < spikeRings; i++) {
            float deg = i * (360f / spikeRings);
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(deg));
            matrices.translate(1.06f, 0f, 0f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-90f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.16f, 0.42f, SPIKE_BASE, SPIKE_TIP);

            // Hai hàng gai phụ hai bên hông
            matrices.push();
            matrices.translate(0f, -0.05f, 0.22f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(28f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.11f, 0.28f, SPIKE_BASE, SPIKE_TIP);
            matrices.pop();

            matrices.push();
            matrices.translate(0f, -0.05f, -0.22f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28f));
            ProceduralMeshHelper.pyramidSpikeY(vc, matrices.peek(), 0.11f, 0.28f, SPIKE_BASE, SPIKE_TIP);
            matrices.pop();

            matrices.pop();
        }
        matrices.pop();
    }
}
