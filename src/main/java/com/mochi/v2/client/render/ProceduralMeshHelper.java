package com.mochi.v2.client.render;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * Thư viện toán học vẽ hình khối 3D thủ tục (Procedural Mesh) bằng VertexConsumer.
 * Không cần model JSON hay texture ngoài — mọi hình khối đều mượt và nhẹ GPU.
 */
public final class ProceduralMeshHelper {
    private ProceduralMeshHelper() {}

    public static void quad(VertexConsumer vc, MatrixStack.Entry entry,
                            float x1, float y1, float z1, int c1,
                            float x2, float y2, float z2, int c2,
                            float x3, float y3, float z3, int c3,
                            float x4, float y4, float z4, int c4) {
        Matrix4f m = entry.getPositionMatrix();
        vc.vertex(m, x1, y1, z1).color(c1);
        vc.vertex(m, x2, y2, z2).color(c2);
        vc.vertex(m, x3, y3, z3).color(c3);
        vc.vertex(m, x4, y4, z4).color(c4);
    }

    public static void tri(VertexConsumer vc, MatrixStack.Entry entry,
                           float x1, float y1, float z1,
                           float x2, float y2, float z2,
                           float x3, float y3, float z3, int color) {
        Matrix4f m = entry.getPositionMatrix();
        vc.vertex(m, x1, y1, z1).color(color);
        vc.vertex(m, x2, y2, z2).color(color);
        vc.vertex(m, x3, y3, z3).color(color);
        vc.vertex(m, x3, y3, z3).color(color);
    }

    public static int lerpColor(int a, int b, float t) {
        t = MathHelper.clamp(t, 0f, 1f);
        int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
        int ra = (int) (aa + (ba - aa) * t);
        int rr = (int) (ar + (br - ar) * t);
        int rg = (int) (ag + (bg - ag) * t);
        int rb = (int) (ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    public static int shadeColor(int rgb, float brightness, int alpha) {
        int r = MathHelper.clamp((int) (((rgb >>> 16) & 0xFF) * brightness), 0, 255);
        int g = MathHelper.clamp((int) (((rgb >>> 8) & 0xFF) * brightness), 0, 255);
        int b = MathHelper.clamp((int) ((rgb & 0xFF) * brightness), 0, 255);
        return (MathHelper.clamp(alpha, 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    /** Vẽ hình trụ / nón cụt dọc theo trục +Z (từ z0 đến z1). */
    public static void taperedCylinderZ(VertexConsumer vc, MatrixStack.Entry entry,
                                        float z0, float r0, int c0,
                                        float z1, float r1, int c1, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float x00 = MathHelper.cos(a0) * r0, y00 = MathHelper.sin(a0) * r0;
            float x01 = MathHelper.cos(a1) * r0, y01 = MathHelper.sin(a1) * r0;
            float x10 = MathHelper.cos(a0) * r1, y10 = MathHelper.sin(a0) * r1;
            float x11 = MathHelper.cos(a1) * r1, y11 = MathHelper.sin(a1) * r1;
            quad(vc, entry, x00, y00, z0, c0, x01, y01, z0, c0, x11, y11, z1, c1, x10, y10, z1, c1);
        }
    }

    /** Vẽ vòng sóng áp lực bẹt trên mặt phẳng XZ. */
    public static void flatRingXZ(VertexConsumer vc, MatrixStack.Entry entry,
                                  float innerR, float outerR, float y, int innerCol, int outerCol, int segs) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float c0 = MathHelper.cos(a0), s0 = MathHelper.sin(a0);
            float c1 = MathHelper.cos(a1), s1 = MathHelper.sin(a1);
            quad(vc, entry,
                    c0 * innerR, y, s0 * innerR, innerCol,
                    c1 * innerR, y, s1 * innerR, innerCol,
                    c1 * outerR, y, s1 * outerR, outerCol,
                    c0 * outerR, y, s0 * outerR, outerCol);
        }
    }

    /** Vẽ khối chóp nhọn 4 cạnh hướng theo vector (+Y cục bộ) để làm gai bánh xe & gai bột mochi. */
    public static void pyramidSpikeY(VertexConsumer vc, MatrixStack.Entry entry,
                                     float baseRadius, float height, int baseColor, int tipColor) {
        float[] bx = { baseRadius, 0f, -baseRadius, 0f };
        float[] bz = { 0f, baseRadius, 0f, -baseRadius };
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            quad(vc, entry,
                    bx[i], 0f, bz[i], baseColor,
                    bx[j], 0f, bz[j], baseColor,
                    0f, height, 0f, tipColor,
                    0f, height, 0f, tipColor);
        }
    }
}
