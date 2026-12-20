package com.mochi.v2.client.render;

import com.mochi.v2.entity.FakeDebrisEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * Renderer cho mảnh địa hình 3D giả (FakeDebrisEntity).
 * Dùng đúng BlockRenderManager & BlockState thật của block mặt đất chỗ va chạm,
 * xoay lộn nhào mượt theo tickDelta rồi chìm biến mất.
 */
public class FakeDebrisEntityRenderer extends EntityRenderer<FakeDebrisEntity, FakeDebrisEntityRenderer.DebrisRenderState> {
    private final BlockRenderManager blockRenderManager;

    public FakeDebrisEntityRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.blockRenderManager = ctx.getBlockRenderManager();
    }

    @Override
    public DebrisRenderState createRenderState() {
        return new DebrisRenderState();
    }

    @Override
    public void updateRenderState(FakeDebrisEntity entity, DebrisRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.blockState = entity.getBlockState();
        state.scale = entity.getDebrisScale();
        state.rotX = MathHelper.lerp(tickDelta, entity.prevRotX, entity.rotX);
        state.rotY = MathHelper.lerp(tickDelta, entity.prevRotY, entity.rotY);
        state.rotZ = MathHelper.lerp(tickDelta, entity.prevRotZ, entity.rotZ);
    }

    @Override
    public void render(DebrisRenderState state, MatrixStack matrices,
                       OrderedRenderCommandQueue queue, CameraRenderState cameraRenderState) {
        if (state.blockState == null) return;
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.rotX));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.rotY));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.rotZ));
        float s = state.scale;
        matrices.scale(s, s, s);
        matrices.translate(-0.5, -0.5, -0.5);

        queue.submitBlock(matrices, state.blockState, state.light, OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
        super.render(state, matrices, queue, cameraRenderState);
    }

    public static class DebrisRenderState extends EntityRenderState {
        public BlockState blockState;
        public float scale = 0.85f;
        public float rotX, rotY, rotZ;
    }
}
