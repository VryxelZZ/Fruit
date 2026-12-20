package com.mochi.v2.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * Vòng bánh Donut 3D mượt (OrganicTorusMesh).
 * Hình xuyến tròn mượt màu trắng bột mochi, đổ bóng 2-3 tông, lỗ giữa sắc nét.
 * Mặt lỗ mặc định quay theo trục Z cục bộ (dễ xoay hướng về phía mục tiêu).
 */
public final class OrganicTorusMesh {
    private static final int MOCHI_WHITE = 0xF7F8FC;
    private static final int MOCHI_SHADOW = 0xCBD3E3;

    private OrganicTorusMesh() {}

    public static void render(VertexConsumer vc, MatrixStack.Entry entry,
                              float majorRadius, float minorRadius,
                              int majorSegs, int minorSegs, int alpha) {
        for (int i = 0; i < majorSegs; i++) {
            float u0 = (float) (i * Math.PI * 2.0 / majorSegs);
            float u1 = (float) ((i + 1) * Math.PI * 2.0 / majorSegs);
            float cu0 = MathHelper.cos(u0), su0 = MathHelper.sin(u0);
            float cu1 = MathHelper.cos(u1), su1 = MathHelper.sin(u1);

            for (int j = 0; j < minorSegs; j++) {
                float v0 = (float) (j * Math.PI * 2.0 / minorSegs);
                float v1 = (float) ((j + 1) * Math.PI * 2.0 / minorSegs);
                float cv0 = MathHelper.cos(v0), sv0 = MathHelper.sin(v0);
                float cv1 = MathHelper.cos(v1), sv1 = MathHelper.sin(v1);

                // Đổ bóng 3 tông theo hướng ánh sáng trên-trước để thấy rõ khối tròn & lỗ giữa
                float shade0 = 0.72f + 0.28f * (sv0 * 0.65f + cv0 * 0.35f);
                float shade1 = 0.72f + 0.28f * (sv1 * 0.65f + cv1 * 0.35f);
                int col0 = ProceduralMeshHelper.lerpColor(
                        ProceduralMeshHelper.shadeColor(MOCHI_SHADOW, 1.0f, alpha),
                        ProceduralMeshHelper.shadeColor(MOCHI_WHITE, 1.0f, alpha),
                        shade0);
                int col1 = ProceduralMeshHelper.lerpColor(
                        ProceduralMeshHelper.shadeColor(MOCHI_SHADOW, 1.0f, alpha),
                        ProceduralMeshHelper.shadeColor(MOCHI_WHITE, 1.0f, alpha),
                        shade1);

                float r0 = majorRadius + minorRadius * cv0;
                float r1 = majorRadius + minorRadius * cv1;

                ProceduralMeshHelper.quad(vc, entry,
                        r0 * cu0, r0 * su0, minorRadius * sv0, col0,
                        r0 * cu1, r0 * su1, minorRadius * sv0, col0,
                        r1 * cu1, r1 * su1, minorRadius * sv1, col1,
                        r1 * cu0, r1 * su0, minorRadius * sv1, col1);
            }
        }
    }
}
