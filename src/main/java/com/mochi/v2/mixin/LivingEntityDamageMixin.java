package com.mochi.v2.mixin;

import com.mochi.v2.network.MochiNetworking;
import com.mochi.v2.network.VfxEventPayload;
import com.mochi.v2.state.MochiStateManager;
import com.mochi.v2.state.PlayerMochiState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin chặn sát thương cho:
 *  1) Caster I-Frame (Miễn nhiễm 100% sát thương trong pha Grab của chiêu [C]).
 *  2) [Passive] Elemental Reflex (Tự động né đòn cận chiến thường khi còn lượt né).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void mochi$interceptDamage(ServerWorld world, DamageSource source, float amount,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerPlayerEntity player)) {
            return;
        }
        PlayerMochiState state = MochiStateManager.get(player);

        // QUY TẮC BẮT BUỘC [C]: Miễn nhiễm 100% sát thương trong suốt animation Grab -> Slam
        if (state.isInvulnerable()) {
            cir.setReturnValue(false);
            return;
        }

        // [Passive] Elemental Reflex: né đòn cận chiến thường nếu có trái & còn lượt né
        if (state.hasFruit && state.dodgeCharges > 0
                && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.isIn(DamageTypeTags.IS_PROJECTILE)
                && !source.isIn(DamageTypeTags.IS_FALL)
                && !source.isIn(DamageTypeTags.IS_FIRE)
                && source.getAttacker() != null) {
            state.dodgeCharges--;
            world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.0, player.getZ(),
                    14, 0.35, 0.55, 0.35, 0.06);
            world.spawnParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.9, player.getZ(),
                    10, 0.4, 0.5, 0.4, 0.05);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.6f, 1.85f);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_SLIME_BLOCK_HIT, SoundCategory.PLAYERS, 0.7f, 1.4f);

            MochiNetworking.sendVfxAround(world, player.getEntityPos(), 48.0, new VfxEventPayload(
                    VfxEventPayload.VFX_ELEMENTAL_DODGE,
                    player.getX(), player.getY() + 0.9, player.getZ(),
                    0, 0, 0, 1.2f, 10, player.getId(), -1
            ));
            MochiStateManager.syncToClient(player);
            cir.setReturnValue(false);
        }
    }
}
