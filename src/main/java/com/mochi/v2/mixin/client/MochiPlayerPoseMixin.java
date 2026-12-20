package com.mochi.v2.mixin.client;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.state.PlayerMochiState;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom Player Animation (KHÔNG dùng swingHand mặc định của game).
 * Tạo tư thế tay/chân/thân riêng biệt khi giữ chiêu và tung chiêu:
 *  - M1 (đấm phải/trái/đôi chéo)
 *  - [Z] (gồng người đưa tay phải giữ nắm đấm bột Haki vàng-đen khổng lồ)
 *  - [X] (cúi dậm đất gọi cột gai)
 *  - [C] (giang tay xoay vòng lốc xoáy quăng cầu gai Haki xanh)
 *  - [V] (giơ cao hai tay điều khiển mái vòm 16 nắm đấm)
 */
@Mixin(BipedEntityModel.class)
public abstract class MochiPlayerPoseMixin {
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V",
            at = @At("TAIL"))
    private void mochi$applyCustomPose(BipedEntityRenderState state, CallbackInfo ci) {
        if (!(state instanceof PlayerEntityRenderState playerState)) return;
        int pose = ClientMochiState.getActivePose(playerState.id);
        if (pose == PlayerMochiState.POSE_NONE) return;

        float t = playerState.age;
        switch (pose) {
            case PlayerMochiState.POSE_M1_RIGHT -> {
                body.yaw = -0.38f;
                rightArm.pitch = -1.55f;
                rightArm.yaw = -0.15f;
                leftArm.pitch = 0.65f;
                leftArm.yaw = 0.25f;
            }
            case PlayerMochiState.POSE_M1_LEFT -> {
                body.yaw = 0.38f;
                leftArm.pitch = -1.55f;
                leftArm.yaw = 0.15f;
                rightArm.pitch = 0.65f;
                rightArm.yaw = -0.25f;
            }
            case PlayerMochiState.POSE_M1_BOTH -> {
                body.pitch = 0.25f;
                rightArm.pitch = -1.62f;
                rightArm.yaw = 0.28f;
                leftArm.pitch = -1.62f;
                leftArm.yaw = -0.28f;
            }
            case PlayerMochiState.POSE_Z_CHARGE -> {
                // Tư thế gồng sức cực ngầu giữ nắm đấm bột mochi khổng lồ trước mặt
                float pulse = MathHelper.sin(t * 0.65f) * 0.06f;
                body.pitch = 0.22f;
                body.yaw = -0.45f;
                rightArm.pitch = -1.48f + pulse;
                rightArm.yaw = -0.12f;
                rightArm.roll = 0.18f;
                leftArm.pitch = 0.52f;
                leftArm.yaw = 0.35f;
                leftArm.roll = -0.35f;
                rightLeg.pitch = -0.35f;
                leftLeg.pitch = 0.42f;
            }
            case PlayerMochiState.POSE_X_SLAM -> {
                // Cúi gập người ấn mạnh hai tay xuống đất triệu hồi cột gai bột Haki
                body.pitch = 0.48f;
                rightArm.pitch = -0.75f;
                leftArm.pitch = -0.75f;
                rightArm.roll = 0.28f;
                leftArm.roll = -0.28f;
                rightLeg.pitch = -0.28f;
                leftLeg.pitch = 0.28f;
            }
            case PlayerMochiState.POSE_C_SPIN -> {
                // Tư thế xoay lốc xoáy: thân hơi nghiêng, tay phải giang ngang kéo dây bột
                body.pitch = 0.18f;
                rightArm.pitch = -1.52f;
                rightArm.roll = -1.15f;
                leftArm.pitch = -0.45f;
                leftArm.roll = -0.65f;
                rightLeg.pitch = MathHelper.sin(t * 0.9f) * 0.35f;
                leftLeg.pitch = -MathHelper.sin(t * 0.9f) * 0.35f;
            }
            case PlayerMochiState.POSE_V_CAST -> {
                // Tư thế chỉ huy mái vòm: giơ cao hai tay hướng lên trời, rung nhẹ theo nhịp đấm
                float beat = MathHelper.sin(t * 1.1f) * 0.14f;
                body.pitch = -0.18f;
                rightArm.pitch = -2.55f + beat;
                rightArm.roll = 0.35f;
                leftArm.pitch = -2.55f - beat;
                leftArm.roll = -0.35f;
            }
            default -> {}
        }
    }
}
