package com.mochi.v2.mixin.client;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.client.render.SpikyDonutWheelMesh;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin biến hình người chơi thành Bánh xe Donut có gai đen (SpikyDonutWheelMesh).
 * Áp dụng chung cho cả chiêu [F] Scorching Donut và Pha 1 chiêu [C] Piercing Clothesline.
 * Khi đang biến hình: ẩn hoàn toàn model người chơi gốc & vẽ bánh xe lăn mượt theo hướng di chuyển.
 */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin extends LivingEntityRenderer<PlayerLikeEntity, PlayerEntityRenderState, PlayerEntityModel> {
    protected PlayerEntityRendererMixin(EntityRendererFactory.Context ctx, PlayerEntityModel model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void mochi$renderWheelInstead(PlayerEntityRenderState state, MatrixStack matrices,
                                          OrderedRenderCommandQueue queue, CameraRenderState cameraState,
                                          CallbackInfo ci) {
        if (!ClientMochiState.isWheelTransformed(state.id)) return;

        float spin = ClientMochiState.getWheelSpinAngle(state.id, 0.5f);
        matrices.push();
        matrices.translate(0.0, 1.05, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.bodyYaw));

        queue.submitCustom(matrices, RenderLayer.getDebugQuads(), (entry, vc) -> {
            MatrixStack local = new MatrixStack();
            local.peek().getPositionMatrix().set(entry.getPositionMatrix());
            local.peek().getNormalMatrix().set(entry.getNormalMatrix());
            SpikyDonutWheelMesh.render(vc, local, spin, 1.15f);
        });

        matrices.pop();
        ci.cancel(); // Ẩn hoàn toàn model người chơi gốc
    }
}
