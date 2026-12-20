package com.mochi.v2.mixin;

import com.mochi.v2.state.MochiStateManager;
import com.mochi.v2.state.PlayerMochiState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Khóa nhảy của người chơi khi đang ở trạng thái Grab Lock ([C]) hoặc True Stun.
 * Target LivingEntity vì phương thức jump() được khai báo trực tiếp tại LivingEntity (không phải PlayerEntity).
 */
@Mixin(LivingEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void mochi$lockJump(CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity player) {
            PlayerMochiState state = MochiStateManager.get(player);
            if (state.isGrabLocked() || state.isTrueStunned()) {
                ci.cancel();
            }
        }
    }
}
