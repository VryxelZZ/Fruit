package com.mochi.v2.mixin.client;

import com.mochi.v2.client.ClientMochiState;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin áp dụng rung Camera Shake mượt theo cường độ va chạm ([Z], [X], [C], [V])
 * và nâng nhẹ góc nhìn khi đang xoay lốc xoáy [C].
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow private float yaw;
    @Shadow private float pitch;

    @Inject(method = "update", at = @At("TAIL"))
    private void mochi$applyCameraShake(World area, Entity focusedEntity, boolean thirdPerson,
                                        boolean inverseView, float tickProgress, CallbackInfo ci) {
        if (ClientMochiState.shakeTicks > 0 && ClientMochiState.shakeIntensity > 0.01f) {
            float power = ClientMochiState.shakeIntensity;
            float t = (focusedEntity != null ? focusedEntity.age : 0) + tickProgress;
            float offsetYaw = (float) Math.sin(t * 11.7) * power * 2.2f;
            float offsetPitch = (float) Math.cos(t * 14.3) * power * 1.8f;
            this.setRotation(this.yaw + offsetYaw, this.pitch + offsetPitch);
        }
    }
}
