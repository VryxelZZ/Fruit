package com.mochi.v2.mixin.client;

import com.mochi.v2.client.ClientMochiState;
import com.mochi.v2.client.MochiV2Client;
import com.mochi.v2.network.SkillActionPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin bắt phím Chuột trái (M1) khi tay không và đã ăn Trái Mochi V2
 * để tung combo 3 nhịp Unstoppable Donuts, đồng thời khóa đánh thường khi đang Grab Lock ([C]).
 */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow public ClientPlayerEntity player;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void mochi$interceptM1(CallbackInfoReturnable<Boolean> cir) {
        if (player == null || !ClientMochiState.localState.hasFruit()) return;

        if (ClientMochiState.localState.grabLocked() || ClientMochiState.localState.trueStunned()) {
            cir.setReturnValue(false);
            return;
        }

        // Kích hoạt combo M1 khi tay không (hoặc cầm không phải vũ khí phá block)
        if (player.getMainHandStack().isEmpty()) {
            MochiV2Client.sendAction(SkillActionPayload.ACTION_M1, true);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void mochi$preventBreakDuringGrab(boolean breaking, CallbackInfo ci) {
        if (ClientMochiState.localState.grabLocked() || ClientMochiState.localState.trueStunned()) {
            ci.cancel();
        }
    }
}
