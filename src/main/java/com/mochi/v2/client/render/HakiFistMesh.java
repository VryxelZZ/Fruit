package com.mochi.v2.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

/**
 * Cánh tay & Nắm đấm Haki 3D (HakiFistMesh).
 *  - Phần gốc sát vòng donut: trắng bột mochi
 *  - Thân tay & nắm đấm: chuyển mượt sang Haki xanh dương đậm bóng loáng (#0F2547 -> #1E4B8F)
 *  - Dải phản sáng xanh nhạt/trắng + vòng nón sóng áp lực trắng bọc quanh thân tay
 */
public final class HakiFistMesh {
    private static final int MOCHI_ROOT = 0xFFF7F8FC;
    private static final int HAKI_DARK = 0xFF0F2547;
    private static final int HAKI_MID = 0xFF1E4B8F;
    private static final int HAKI_SPEC = 0xFFD6EAFF;
    private static final int SHOCK_WHITE = 0xCCFFFFFF;

    private HakiFistMesh() {}

    /** Vẽ cánh tay & nắm đấm hướng dọc trục +Z có chiều dài `length`. */
    public static void render(VertexConsumer vc, MatrixStack.Entry entry,
                              float length, float baseRadius, int alpha) {
        if (length < 0.25f) return;
        int rootCol = ProceduralMeshHelper.shadeColor(MOCHI_ROOT, 1.0f, alpha);
        int darkCol = ProceduralMeshHelper.shadeColor(HAKI_DARK, 1.0f, alpha);
        int midCol = ProceduralMeshHelper.shadeColor(HAKI_MID, 1.0f, alpha);
        int specCol = ProceduralMeshHelper.shadeColor(HAKI_SPEC, 1.0f, alpha);
        int shockCol = ProceduralMeshHelper.shadeColor(SHOCK_WHITE, 1.0f, (int) (alpha * 0.72f));
        int shockFade = ProceduralMeshHelper.shadeColor(0xFFFFFF, 1.0f, 0);

        // 1. Gốc trắng bột mochi (0 -> 20% chiều dài)
        float z1 = length * 0.20f;
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, 0f, baseRadius * 0.72f, rootCol, z1, baseRadius * 0.85f, rootCol, 14);

        // 2. Đoạn chuyển tiếp trắng -> Haki xanh dương đậm (20% -> 36%)
        float z2 = length * 0.36f;
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, z1, baseRadius * 0.85f, rootCol, z2, baseRadius * 0.92f, darkCol, 14);

        // 3. Thân tay bọc Haki xanh dương đậm bóng loáng (36% -> 82%)
        float z3 = length * 0.82f;
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, z2, baseRadius * 0.92f, darkCol, z3, baseRadius * 1.15f, midCol, 14);

        // 4. Dải phản sáng Haki chạy dọc thân
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, z2, baseRadius * 0.35f, specCol, z3, baseRadius * 0.48f, specCol, 8);

        // 5. Nắm đấm Haki khổng lồ phình lớn ở đầu (82% -> 100%)
        float z4 = length * 0.93f;
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, z3, baseRadius * 1.48f, midCol, z4, baseRadius * 1.62f, darkCol, 14);
        ProceduralMeshHelper.taperedCylinderZ(vc, entry, z4, baseRadius * 1.62f, darkCol, length, baseRadius * 0.62f, specCol, 14);

        // 6. Các vòng nón sóng áp lực trắng bọc quanh thân tay
        float[] ringZ = { length * 0.48f, length * 0.68f };
        for (float rz : ringZ) {
            ProceduralMeshHelper.taperedCylinderZ(vc, entry,
                    rz - 0.15f, baseRadius * 1.18f, shockCol,
                    rz + 0.55f, baseRadius * 2.05f, shockFade, 16);
        }
    }
}
