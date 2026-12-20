package com.mochi.v2.mixin.client;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.client.render.SpikyDonutWheelMesh;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin biến hình người chơi thành Bánh xe Donut có gai đen (SpikyDonutWheelMesh).
 * Target LivingEntityRenderer (nơi khai báo render(...)) để đảm bảo an toàn khi remap trên 1.21.11.
 * Áp dụng chung cho cả chiêu [F] Scorching Donut và Pha 1 chiêu [C] Piercing Clothesline.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void mochi$renderWheelInstead(LivingEntityRenderState state, MatrixStack matrices,
                                          OrderedRenderCommandQueue queue, CameraRenderState cameraState,
                                          CallbackInfo ci) {
        if (!(state instanceof PlayerEntityRenderState playerState)) return;
        if (!ClientMochiState.isWheelTransformed(playerState.id)) return;

        float spin = ClientMochiState.getWheelSpinAngle(playerState.id, 0.5f);
        matrices.push();
        matrices.translate(0.0, 1.05, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-playerState.bodyYaw));

        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, vc) -> {
            MatrixStack local = new MatrixStack();
            local.peek().getPositionMatrix().set(entry.getPositionMatrix());
            local.peek().getNormalMatrix().set(entry.getNormalMatrix());
            SpikyDonutWheelMesh.render(vc, local, spin, 1.15f);
        });

        matrices.pop();
        ci.cancel(); // Ẩn hoàn toàn model người chơi gốc
    }
}
