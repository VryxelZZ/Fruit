package com.mochi.v2.skill;

import com.mochi.v2.entity.FakeDebrisEntity;
import com.mochi.v2.network.MochiNetworking;
import com.mochi.v2.network.SkillActionPayload;
import com.mochi.v2.network.VfxEventPayload;
import com.mochi.v2.state.MochiStateManager;
import com.mochi.v2.state.PlayerMochiState;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FluidState;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.UUID;

/**
 * Xử lý toàn bộ logic chiến đấu phía Server cho bộ kỹ năng Trái Mochi V2:
 *  - [M1] Unstoppable Donuts (combo 3 nhịp)
 *  - [Z]  Missile Jab (tụ lực tối đa ~1.2s -> nổ cầu lửa + vũng bột)
 *  - [X]  Pastry River (2 nhịp: sóng bột làm chậm -> gai bột hất tung)
 *  - [C]  Piercing Clothesline (5 pha: Lăn bánh xe -> Grab Lock & I-frame -> Xoay lốc xoáy 3D -> Quật đất -> Impact Frame + Sét Haki + FakeDebris)
 *  - [V]  Dough Fist Fusillade (Mái vòm Donut 6-8 vòng + 16 Hit liên hoàn + Crater FakeDebris)
 *  - [F]  Scorching Donut (Bánh xe gai lăn tốc độ, đi trên mặt nước, hiệu ứng thích ứng địa hình)
 */
public final class MochiSkillHandler {
    private static final int WHITE_DUST = 0xF5F5F7;
    private static final int GOLD_DUST = 0xFFD966;

    private MochiSkillHandler() {}

    public static void handleAction(ServerPlayerEntity player, int actionId, boolean pressed) {
        PlayerMochiState state = MochiStateManager.get(player);
        if (!state.hasFruit) return;

        // Khi đang Grab Lock ([C]) hoặc bị True Stun -> chặn hoàn toàn mọi input kỹ năng
        if (state.isGrabLocked() || state.isTrueStunned()) {
            return;
        }

        switch (actionId) {
            case SkillActionPayload.ACTION_M1 -> {
                if (pressed) performM1(player, state);
            }
            case SkillActionPayload.ACTION_Z -> {
                if (pressed) startChargeZ(player, state);
                else releaseZ(player, state);
            }
            case SkillActionPayload.ACTION_X -> {
                if (pressed) performX(player, state);
            }
            case SkillActionPayload.ACTION_C -> {
                if (pressed) startC(player, state);
            }
            case SkillActionPayload.ACTION_V -> {
                if (pressed) startV(player, state);
                else state.holdingV = false;
            }
            case SkillActionPayload.ACTION_F -> {
                if (pressed) toggleF(player, state, true);
                else toggleF(player, state, false);
            }
            default -> {}
        }
        MochiStateManager.syncToClient(player);
    }

    public static void tickActiveSkills(ServerPlayerEntity player, PlayerMochiState state) {
        ServerWorld world = player.getEntityWorld();

        // Tick [Z] tụ lực
        if (state.chargingZ) {
            state.chargeTicksZ = Math.min(state.chargeTicksZ + 1, PlayerMochiState.MAX_CHARGE_Z);
            state.setPose(PlayerMochiState.POSE_Z_CHARGE, 4);
            if (state.chargeTicksZ % 2 == 0 || state.chargeTicksZ == 1) {
                Vec3d handPos = getRightHandWorldPos(player, 1.35);
                world.spawnParticles(ParticleTypes.CLOUD, handPos.x, handPos.y, handPos.z, 4, 0.3, 0.3, 0.3, -0.04);
                world.spawnParticles(ParticleTypes.FLAME, handPos.x, handPos.y, handPos.z, 3, 0.22, 0.22, 0.22, 0.02);
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, handPos.x, handPos.y, handPos.z, 2, 0.25, 0.25, 0.25, 0.06);
                BlockState zGround = world.getBlockState(BlockPos.ofFloored(player.getX(), player.getY() - 0.5, player.getZ()));
                if (!zGround.isAir()) {
                    world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, zGround),
                            player.getX(), player.getY() + 0.15, player.getZ(), 5, 0.7, 0.15, 0.7, 0.08);
                }
                MochiNetworking.sendVfxAround(world, handPos, 48, new VfxEventPayload(
                        VfxEventPayload.VFX_Z_CHARGE_ORB,
                        handPos.x, handPos.y, handPos.z,
                        player.getRotationVector().x, player.getRotationVector().y, player.getRotationVector().z,
                        0.45f + 0.55f * (state.chargeTicksZ / (float) PlayerMochiState.MAX_CHARGE_Z),
                        4, player.getId(), -1
                ));
            }
            if (state.chargeTicksZ >= PlayerMochiState.MAX_CHARGE_Z) {
                releaseZ(player, state);
            }
        }

        // Tick [X] Pastry River (2 nhịp)
        if (state.xActiveTicks > 0) {
            tickX(player, world, state);
        }

        // Tick [C] Piercing Clothesline (5 pha)
        if (state.cPhase > 0) {
            tickC(player, world, state);
        }

        // Tick [V] Dough Fist Fusillade (16 hit liên hoàn)
        if (state.vActiveTicks > 0) {
            tickV(player, world, state);
        }

        // Tick [F] Scorching Donut
        if (state.fActive) {
            tickF(player, world, state);
        }
    }

    // ==================== [M1] UNSTOPPABLE DONUTS ====================
    private static void performM1(ServerPlayerEntity player, PlayerMochiState state) {
        if (state.m1Cooldown > 0 || state.fActive || state.cPhase > 0) return;

        ServerWorld world = player.getEntityWorld();
        Vec3d look = player.getRotationVector().normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        if (right.lengthSquared() < 0.001) right = new Vec3d(1, 0, 0);

        int step = state.m1ComboStep; // 0: phải, 1: trái, 2: đôi chéo finisher
        state.m1ComboStep = (step + 1) % 3;
        state.m1ComboResetTicks = 32;
        state.m1Cooldown = (step == 2) ? 14 : 8;

        double reach = (step == 2) ? 15.0 : 13.5;
        Vec3d eye = player.getEyePos();
        Vec3d targetCenter = eye.add(look.multiply(reach));

        if (step == 0 || step == 1) {
            state.setPose(step == 0 ? PlayerMochiState.POSE_M1_RIGHT : PlayerMochiState.POSE_M1_LEFT, 10);
            double side = (step == 0) ? 1.55 : -1.55;
            Vec3d donutOrigin = eye.add(right.multiply(side)).add(0, -0.1, 0).add(look.multiply(0.9));
            spawnM1Punch(world, player, donutOrigin, targetCenter, step == 0 ? 1.0f : -1.0f, 6.0f, 0.55);
        } else {
            state.setPose(PlayerMochiState.POSE_M1_BOTH, 14);
            // Finisher: 2 vòng donut 2 bên phóng chéo hội tụ tại tâm ngắm
            Vec3d rightOrigin = eye.add(right.multiply(1.95)).add(0, 0.25, 0).add(look.multiply(0.8));
            Vec3d leftOrigin = eye.add(right.multiply(-1.95)).add(0, 0.25, 0).add(look.multiply(0.8));
            spawnM1Punch(world, player, rightOrigin, targetCenter, 1.25f, 5.5f, 1.45);
            spawnM1Punch(world, player, leftOrigin, targetCenter, -1.25f, 5.5f, 1.45);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.7f, 1.4f);
            MochiNetworking.sendVfxAround(world, targetCenter, 48, new VfxEventPayload(
                    VfxEventPayload.VFX_V_GROUND_SHOCK,
                    targetCenter.x, targetCenter.y, targetCenter.z, 0, 0, 0, 2.2f, 12, player.getId(), -1
            ));
        }

        // Vũng bột trắng + hạt địa hình thật bắn tung dưới chân
        world.spawnParticles(new DustParticleEffect(WHITE_DUST, 1.8f),
                player.getX(), player.getY() + 0.12, player.getZ(), 14, 0.9, 0.08, 0.9, 0.04);
        BlockState m1Ground = world.getBlockState(BlockPos.ofFloored(player.getX(), player.getY() - 0.5, player.getZ()));
        if (!m1Ground.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, m1Ground),
                    player.getX(), player.getY() + 0.12, player.getZ(), 10, 0.75, 0.15, 0.75, 0.08);
        }
        if (step == 2) {
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, targetCenter.x, targetCenter.y + 0.1, targetCenter.z, 8, 1.0, 0.4, 1.0, 0.05);
            spawnFakeDebrisBurst(world, targetCenter, 5, 0.45f, 0.7f);
        }
    }

    private static void spawnM1Punch(ServerWorld world, ServerPlayerEntity player,
                                     Vec3d origin, Vec3d target, float sideScale, float dmg, double knockback) {
        MochiNetworking.sendVfxAround(world, origin, 64, new VfxEventPayload(
                VfxEventPayload.VFX_M1_DONUT_PUNCH,
                origin.x, origin.y, origin.z,
                target.x, target.y, target.z,
                Math.abs(sideScale), 11, player.getId(), -1
        ));

        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 0.9f, 0.75f);
        world.playSound(null, origin.x, origin.y, origin.z,
                SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, SoundCategory.PLAYERS, 0.8f, 1.2f);

        Vec3d dir = target.subtract(origin).normalize();
        double dist = target.distanceTo(origin);
        Box search = new Box(origin, target).expand(1.8);
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, search,
                ent -> ent != player && ent.isAlive())) {
            if (distanceToSegment(e.getEntityPos().add(0, e.getHeight() * 0.5, 0), origin, origin.add(dir.multiply(dist))) < 1.85) {
                e.damage(world, player.getDamageSources().playerAttack(player), dmg);
                e.addVelocity(dir.x * knockback, 0.22 * knockback, dir.z * knockback);
                e.velocityDirty = true;
                world.spawnParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 0.9, e.getZ(), 12, 0.4, 0.4, 0.4, 0.1);
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 0.9, e.getZ(), 10, 0.35, 0.35, 0.35, 0.16);
                BlockState hitGround = world.getBlockState(BlockPos.ofFloored(e.getX(), e.getY() - 0.5, e.getZ()));
                if (!hitGround.isAir()) {
                    world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, hitGround),
                            e.getX(), e.getY() + 0.2, e.getZ(), 10, 0.45, 0.25, 0.45, 0.12);
                }
            }
        }
    }

    // ==================== [Z] MISSILE JAB ====================
    private static void startChargeZ(ServerPlayerEntity player, PlayerMochiState state) {
        if (state.cdZ > 0 || state.chargingZ || state.fActive || state.cPhase > 0) return;
        state.chargingZ = true;
        state.chargeTicksZ = 0;
        state.setPose(PlayerMochiState.POSE_Z_CHARGE, 30);
        player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_SLIME_BLOCK_PLACE, SoundCategory.PLAYERS, 0.8f, 0.65f);
    }

    private static void releaseZ(ServerPlayerEntity player, PlayerMochiState state) {
        if (!state.chargingZ) return;
        ServerWorld world = player.getEntityWorld();
        float power = Math.max(0.35f, state.chargeTicksZ / (float) PlayerMochiState.MAX_CHARGE_Z);
        state.chargingZ = false;
        state.chargeTicksZ = 0;
        state.cdZ = PlayerMochiState.MAX_CD_Z;
        player.swingHand(Hand.MAIN_HAND, true);

        Vec3d start = player.getEyePos();
        Vec3d dir = player.getRotationVector().normalize();
        double maxDist = 14.0 + power * 10.0;
        Vec3d end = start.add(dir.multiply(maxDist));

        BlockHitResult bhr = world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        Vec3d impact = (bhr.getType() != HitResult.Type.MISS) ? bhr.getPos() : end;

        // Ưu tiên trúng entity gần đường phóng
        Box box = new Box(start, impact).expand(1.6);
        LivingEntity hitEntity = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box, ent -> ent != player && ent.isAlive())) {
            double d = distanceToSegment(e.getEntityPos().add(0, e.getHeight() * 0.5, 0), start, impact);
            if (d < 1.9 && e.squaredDistanceTo(player) < bestDist) {
                bestDist = e.squaredDistanceTo(player);
                hitEntity = e;
            }
        }
        if (hitEntity != null) {
            impact = hitEntity.getEntityPos().add(0, hitEntity.getHeight() * 0.5, 0);
        }

        // Gửi nắm đấm phóng tới + nổ cầu lửa 3D vàng-cam-đỏ
        MochiNetworking.sendVfxAround(world, impact, 72, new VfxEventPayload(
                VfxEventPayload.VFX_M1_DONUT_PUNCH,
                start.x, start.y - 0.15, start.z,
                impact.x, impact.y, impact.z,
                1.35f + power * 0.6f, 12, player.getId(), -1
        ));
        MochiNetworking.sendVfxAround(world, impact, 72, new VfxEventPayload(
                VfxEventPayload.VFX_Z_EXPLOSION,
                impact.x, impact.y, impact.z,
                0, 0, 0,
                2.5f + power * 1.8f, 22, player.getId(), -1
        ));
        sendCameraShake(world, impact, 36, 0.55f + power * 0.45f, 10);

        // Hạt vanilla nổ + khói cột dày + vũng bột trắng
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
        world.spawnParticles(ParticleTypes.FLAME, impact.x, impact.y, impact.z, 38, 1.4, 1.1, 1.4, 0.16);
        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, impact.x, impact.y + 0.5, impact.z, 22, 1.0, 1.6, 1.0, 0.06);
        world.spawnParticles(new DustParticleEffect(WHITE_DUST, 2.2f), impact.x, impact.y - 0.3, impact.z, 32, 2.2, 0.25, 2.2, 0.03);

        world.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.4f, 0.72f);
        world.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS, 1.2f, 0.6f);

        double blastRadius = 3.8 + power * 1.8;
        float dmg = 10.0f + power * 14.0f;
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                Box.of(impact, blastRadius * 2, blastRadius * 2, blastRadius * 2),
                ent -> ent != player && ent.isAlive())) {
            e.damage(world, player.getDamageSources().playerAttack(player), dmg);
            e.setOnFireFor(3);
            Vec3d kb = e.getEntityPos().subtract(impact).normalize().add(0, 0.48, 0).multiply(1.3 + power * 0.7);
            e.addVelocity(kb.x, kb.y, kb.z);
            e.velocityDirty = true;
        }
        world.spawnParticles(ParticleTypes.LARGE_SMOKE, impact.x, impact.y + 0.8, impact.z, 20, 1.4, 1.2, 1.4, 0.07);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y + 0.4, impact.z, 26, 1.6, 0.9, 1.6, 0.22);
        BlockState zImpactGround = world.getBlockState(BlockPos.ofFloored(impact.x, impact.y - 0.5, impact.z));
        if (!zImpactGround.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, zImpactGround),
                    impact.x, impact.y + 0.25, impact.z, 28, 1.8, 0.7, 1.8, 0.2);
        }
        spawnFakeDebrisBurst(world, impact, 14, 0.65f, 1.05f);
    }

    // ==================== [X] PASTRY RIVER ====================
    private static void performX(ServerPlayerEntity player, PlayerMochiState state) {
        if (state.cdX > 0 || state.xActiveTicks > 0 || state.fActive || state.cPhase > 0) return;
        ServerWorld world = player.getEntityWorld();
        Vec3d look = player.getRotationVector();
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        if (flat.lengthSquared() < 0.001) flat = new Vec3d(0, 0, 1);

        state.cdX = PlayerMochiState.MAX_CD_X;
        state.setPose(PlayerMochiState.POSE_X_SLAM, 22);
        state.xActiveTicks = 30;
        state.xDir = flat;
        state.xCenter = player.getEntityPos().add(flat.multiply(6.5));

        // Nhịp 1: Hồ bột mochi + cột sóng bột giữ chân
        MochiNetworking.sendVfxAround(world, state.xCenter, 64, new VfxEventPayload(
                VfxEventPayload.VFX_X_PASTRY_WAVE,
                state.xCenter.x, state.xCenter.y, state.xCenter.z,
                flat.x, 0, flat.z, 4.5f, 34, player.getId(), -1
        ));
        world.playSound(null, state.xCenter.x, state.xCenter.y, state.xCenter.z,
                SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, SoundCategory.PLAYERS, 1.3f, 0.65f);
        world.spawnParticles(ParticleTypes.CLOUD, state.xCenter.x, state.xCenter.y + 0.4, state.xCenter.z,
                48, 3.4, 0.7, 3.4, 0.09);
        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, state.xCenter.x, state.xCenter.y + 0.35, state.xCenter.z,
                16, 2.8, 0.45, 2.8, 0.05);
        BlockState xGround1 = world.getBlockState(BlockPos.ofFloored(state.xCenter.x, state.xCenter.y - 0.5, state.xCenter.z));
        if (!xGround1.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, xGround1),
                    state.xCenter.x, state.xCenter.y + 0.2, state.xCenter.z, 32, 3.2, 0.35, 3.2, 0.14);
        }
        spawnFakeDebrisBurst(world, state.xCenter, 6, 0.55f, 0.8f);

        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                Box.of(state.xCenter, 9.5, 4.5, 9.5), ent -> ent != player && ent.isAlive())) {
            e.damage(world, player.getDamageSources().playerAttack(player), 7.5f);
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 5, false, false));
        }
    }

    private static void tickX(ServerPlayerEntity player, ServerWorld world, PlayerMochiState state) {
        state.xActiveTicks--;
        // Nhịp 2 tại tick 14: Gai bột mochi trắng đâm tua tủa lên trời + hất tung
        if (state.xActiveTicks == 16) {
            MochiNetworking.sendVfxAround(world, state.xCenter, 64, new VfxEventPayload(
                    VfxEventPayload.VFX_X_MOCHI_SPIKES,
                    state.xCenter.x, state.xCenter.y, state.xCenter.z,
                    state.xDir.x, 0, state.xDir.z, 5.0f, 22, player.getId(), -1
            ));
            MochiNetworking.sendVfxAround(world, state.xCenter, 64, new VfxEventPayload(
                    VfxEventPayload.VFX_V_GROUND_SHOCK,
                    state.xCenter.x, state.xCenter.y + 0.1, state.xCenter.z,
                    0, 0, 0, 5.2f, 16, player.getId(), -1
            ));
            sendCameraShake(world, state.xCenter, 32, 0.6f, 8);
            world.playSound(null, state.xCenter.x, state.xCenter.y, state.xCenter.z,
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.65f, 1.35f);
            world.spawnParticles(ParticleTypes.CLOUD, state.xCenter.x, state.xCenter.y + 1.5, state.xCenter.z,
                    40, 2.8, 1.8, 2.8, 0.12);

            for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                    Box.of(state.xCenter, 9.5, 6.0, 9.5), ent -> ent != player && ent.isAlive())) {
                e.damage(world, player.getDamageSources().playerAttack(player), 12.5f);
                e.setVelocity(e.getVelocity().x * 0.2, 1.08, e.getVelocity().z * 0.2);
                e.velocityDirty = true;
            }
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, state.xCenter.x, state.xCenter.y + 1.2, state.xCenter.z,
                    24, 2.6, 1.4, 2.6, 0.2);
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, state.xCenter.x, state.xCenter.y + 0.8, state.xCenter.z,
                    18, 2.4, 1.2, 2.4, 0.08);
            BlockState xGround2 = world.getBlockState(BlockPos.ofFloored(state.xCenter.x, state.xCenter.y - 0.5, state.xCenter.z));
            if (!xGround2.isAir()) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, xGround2),
                        state.xCenter.x, state.xCenter.y + 0.3, state.xCenter.z, 38, 3.0, 1.1, 3.0, 0.22);
            }
            spawnFakeDebrisBurst(world, state.xCenter, 16, 0.7f, 1.1f);
        }
    }

    // ==================== [C] PIERCING CLOTHESLINE (5 PHA) ====================
    private static void startC(ServerPlayerEntity player, PlayerMochiState state) {
        if (state.cdC > 0 || state.cPhase > 0 || state.fActive) return;
        ServerWorld world = player.getEntityWorld();
        Vec3d look = player.getRotationVector();
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        if (flat.lengthSquared() < 0.001) flat = new Vec3d(0, 0, 1);

        state.cdC = PlayerMochiState.MAX_CD_C;
        state.cPhase = 1; // Pha 1: Biến thành Bánh xe Donut lăn lao tốc độ cao
        state.cTicks = 0;
        state.cDashDir = flat;
        state.cBaseYaw = player.getYaw();
        state.cTargetUuid = null;

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.2f);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, SoundCategory.PLAYERS, 1.1f, 0.9f);
    }

    private static void tickC(ServerPlayerEntity player, ServerWorld world, PlayerMochiState state) {
        state.cTicks++;

        switch (state.cPhase) {
            case 1 -> {
                // Pha 1 (0.0s - 0.9s | 18 ticks): Bánh xe donut gai TỰ LƯỚT TỚI theo hướng tâm ngắm (không cần bấm WASD)
                state.wheelSpinAngle += 0.95f;
                Vec3d look = player.getRotationVector();
                Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
                if (flat.lengthSquared() > 0.001) state.cDashDir = flat;
                double vyC = player.isOnGround() ? 0.02 : Math.max(player.getVelocity().y, -0.15);
                player.setVelocity(state.cDashDir.x * 1.55, vyC, state.cDashDir.z * 1.55);
                player.velocityDirty = true;
                world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.35, player.getZ(),
                        5, 0.4, 0.25, 0.4, 0.05);
                world.spawnParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getY() + 0.6, player.getZ(),
                        1, 0.2, 0.2, 0.2, 0);
                world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.25, player.getZ(),
                        3, 0.4, 0.2, 0.4, 0.05);
                BlockState cGround1 = world.getBlockState(BlockPos.ofFloored(player.getX(), player.getY() - 0.5, player.getZ()));
                if (!cGround1.isAir()) {
                    world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, cGround1),
                            player.getX(), player.getY() + 0.15, player.getZ(), 10, 0.5, 0.2, 0.5, 0.1);
                }

                // Tìm mục tiêu đầu tiên va chạm
                List<LivingEntity> hits = world.getEntitiesByClass(LivingEntity.class,
                        player.getBoundingBox().expand(1.55), e -> e != player && e.isAlive());
                if (!hits.isEmpty()) {
                    LivingEntity target = hits.get(0);
                    state.cTargetUuid = target.getUuid();
                    state.cPivotPos = player.getEntityPos();
                    state.cPhase = 2; // Chuyển sang Grab Lock + I-frame
                    state.cTicks = 0;

                    // Hit 1
                    target.damage(world, player.getDamageSources().playerAttack(player), 8.0f);
                    world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 1.0, target.getZ(),
                            18, 0.4, 0.5, 0.4, 0.15);
                    world.spawnParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(),
                            10, 0.3, 0.4, 0.3, 0.08);
                    world.playSound(null, target.getX(), target.getY(), target.getZ(),
                            SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.3f, 0.8f);
                    sendCameraShake(world, target.getEntityPos(), 24, 0.45f, 6);
                } else if (state.cTicks >= 18) {
                    // Trượt -> giải biến hình & kết thúc chiêu
                    state.cPhase = 0;
                    state.cTicks = 0;
                }
            }
            case 2 -> {
                // Pha 2 (0.6s - 0.9s | 6 ticks): Khóa cứng Caster (I-frame) & kéo sợi dây bột mochi
                lockCasterAndTarget(player, world, state, state.cPivotPos.add(state.cDashDir.multiply(4.6)).add(0, 1.1, 0), 6);
                if (state.cTicks >= 6) {
                    state.cPhase = 3;
                    state.cTicks = 0;
                    MochiNetworking.sendVfxAround(world, state.cPivotPos, 72, new VfxEventPayload(
                            VfxEventPayload.VFX_C_CYCLONE,
                            state.cPivotPos.x, state.cPivotPos.y, state.cPivotPos.z,
                            0, 0, 0, 5.2f, 34, player.getId(), getTargetId(world, state.cTargetUuid)
                    ));
                    world.playSound(null, state.cPivotPos.x, state.cPivotPos.y, state.cPivotPos.z,
                            SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.PLAYERS, 1.2f, 1.35f);
                }
            }
            case 3 -> {
                // Pha 3 (0.9s - 2.5s | 32 ticks): Xoay vòng vòng cực nhanh 3.5+ vòng tăng tốc tạo lốc xoáy 3D
                float progress = state.cTicks / 32.0f;
                float angle = state.cBaseYaw * MathHelper.RADIANS_PER_DEGREE
                        + progress * progress * (float) (Math.PI * 2 * 3.8);
                double radius = 4.6 + Math.sin(progress * Math.PI) * 1.1;
                double height = 1.1 + progress * 2.2;
                Vec3d orbitPos = state.cPivotPos.add(
                        Math.cos(angle) * radius,
                        height,
                        Math.sin(angle) * radius
                );
                lockCasterAndTarget(player, world, state, orbitPos, 4);
                player.setYaw((float) Math.toDegrees(angle) - 90f);

                state.setPose(PlayerMochiState.POSE_C_SPIN, 6);
                if (state.cTicks % 2 == 0) {
                    world.spawnParticles(ParticleTypes.CLOUD, orbitPos.x, orbitPos.y, orbitPos.z, 4, 0.25, 0.25, 0.25, 0.04);
                    world.spawnParticles(new DustParticleEffect(GOLD_DUST, 1.6f),
                            state.cPivotPos.x + Math.cos(angle) * (radius * 0.85),
                            state.cPivotPos.y + 0.3,
                            state.cPivotPos.z + Math.sin(angle) * (radius * 0.85),
                            4, 0.25, 0.15, 0.25, 0.04);
                    BlockState cSwirlGround = world.getBlockState(BlockPos.ofFloored(state.cPivotPos.x, state.cPivotPos.y - 0.5, state.cPivotPos.z));
                    if (!cSwirlGround.isAir()) {
                        world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, cSwirlGround),
                                state.cPivotPos.x + Math.cos(angle) * (radius * 0.7),
                                state.cPivotPos.y + 0.2,
                                state.cPivotPos.z + Math.sin(angle) * (radius * 0.7),
                                6, 0.4, 0.2, 0.4, 0.1);
                    }
                    world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, orbitPos.x, orbitPos.y, orbitPos.z, 3, 0.3, 0.3, 0.3, 0.12);
                    world.playSound(null, orbitPos.x, orbitPos.y, orbitPos.z,
                            SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.6f, 1.0f + progress * 0.85f);
                }
                if (state.cTicks >= 32) {
                    state.cPhase = 4;
                    state.cTicks = 0;
                }
            }
            case 4 -> {
                // Pha 4 (2.5s - 3.2s | 14 ticks): Kéo vút lên đỉnh cao & quật cắm thẳng xuống đất
                float t = state.cTicks / 14.0f;
                Vec3d slamSpot = state.cPivotPos.add(state.cDashDir.multiply(4.5));
                Vec3d arcPos;
                if (t < 0.55f) {
                    float up = t / 0.55f;
                    arcPos = state.cPivotPos.add(state.cDashDir.multiply(2.0 * up))
                            .add(0, 3.2 + Math.sin(up * Math.PI * 0.5) * 6.5, 0);
                } else {
                    float down = (t - 0.55f) / 0.45f;
                    arcPos = state.cPivotPos.add(state.cDashDir.multiply(2.0 + 2.5 * down))
                            .add(0, MathHelper.lerp(down * down, 9.7, 0.15), 0);
                }
                lockCasterAndTarget(player, world, state, arcPos, 4);

                if (state.cTicks >= 14) {
                    state.cPhase = 5;
                    state.cTicks = 0;
                    executeCSlamImpact(player, world, state, slamSpot);
                }
            }
            case 5 -> {
                // Pha 5 (3.2s - 4.2s | 20 ticks): Giữ khóa ngắn sau cú nện rồi gỡ I-frame + thả mục tiêu
                player.setVelocity(0, 0, 0);
                player.velocityDirty = true;
                if (state.cTicks >= 20) {
                    Entity target = (state.cTargetUuid != null) ? world.getEntity(state.cTargetUuid) : null;
                    if (target instanceof ServerPlayerEntity tp) {
                        PlayerMochiState ts = MochiStateManager.get(tp);
                        ts.trueStunTicks = 20; // Choáng thêm ~1s
                        ts.forcedTargetPos = null;
                    } else if (target instanceof LivingEntity tl) {
                        tl.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 24, 5, false, false));
                    }
                    state.cPhase = 0;
                    state.cTicks = 0;
                    state.cTargetUuid = null;
                }
            }
            default -> state.cPhase = 0;
        }
    }

    private static void lockCasterAndTarget(ServerPlayerEntity player, ServerWorld world,
                                            PlayerMochiState state, Vec3d targetPos, int stunRefresh) {
        // Caster đứng làm trục, bị khóa di chuyển & miễn sát thương (I-frame)
        player.setVelocity(0, 0, 0);
        player.velocityDirty = true;
        player.requestTeleport(state.cPivotPos.x, state.cPivotPos.y, state.cPivotPos.z);

        Entity target = (state.cTargetUuid != null) ? world.getEntity(state.cTargetUuid) : null;
        if (target instanceof LivingEntity tl && tl.isAlive()) {
            tl.setVelocity(0, 0, 0);
            tl.velocityDirty = true;
            tl.requestTeleport(targetPos.x, targetPos.y, targetPos.z);
            tl.fallDistance = 0f;
            if (tl instanceof ServerPlayerEntity tp) {
                PlayerMochiState ts = MochiStateManager.get(tp);
                ts.trueStunTicks = Math.max(ts.trueStunTicks, stunRefresh);
                ts.forcedTargetPos = targetPos;
            }
            Vec3d hand = player.getEntityPos().add(0, 1.25, 0);
            MochiNetworking.sendVfxAround(world, hand, 72, new VfxEventPayload(
                    VfxEventPayload.VFX_C_TETHER,
                    hand.x, hand.y, hand.z,
                    targetPos.x, targetPos.y + 0.8, targetPos.z,
                    0.38f, 3, player.getId(), tl.getId()
            ));
        }
    }

    private static void executeCSlamImpact(ServerPlayerEntity player, ServerWorld world,
                                           PlayerMochiState state, Vec3d slamSpot) {
        Entity target = (state.cTargetUuid != null) ? world.getEntity(state.cTargetUuid) : null;
        if (target instanceof LivingEntity tl && tl.isAlive()) {
            tl.damage(world, player.getDamageSources().playerAttack(player), 22.0f);
            tl.addVelocity(0, 0.45, 0);
            tl.velocityDirty = true;
        }
        // Sát thương lan quanh điểm nện
        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                Box.of(slamSpot, 9.0, 4.5, 9.0), ent -> ent != player && ent.isAlive())) {
            if (target == null || !e.getUuid().equals(target.getUuid())) {
                e.damage(world, player.getDamageSources().playerAttack(player), 12.0f);
                Vec3d out = e.getEntityPos().subtract(slamSpot).normalize().add(0, 0.5, 0).multiply(1.1);
                e.addVelocity(out.x, out.y, out.z);
                e.velocityDirty = true;
            }
        }

        // Anime Impact Frame + 16 tia sét Haki + Sóng xung kích + Camera Shake cực mạnh
        MochiNetworking.sendVfxAround(world, slamSpot, 80, new VfxEventPayload(
                VfxEventPayload.VFX_C_SLAM_IMPACT,
                slamSpot.x, slamSpot.y + 0.12, slamSpot.z,
                0, 0, 0, 7.5f, 28, player.getId(), -1
        ));
        sendCameraShake(world, slamSpot, 48, 1.35f, 16);

        world.playSound(null, slamSpot.x, slamSpot.y, slamSpot.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.8f, 0.55f);
        world.playSound(null, slamSpot.x, slamSpot.y, slamSpot.z,
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.1f, 0.9f);
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, slamSpot.x, slamSpot.y + 0.2, slamSpot.z, 2, 0.5, 0.2, 0.5, 0);
        world.spawnParticles(ParticleTypes.CLOUD, slamSpot.x, slamSpot.y + 0.3, slamSpot.z, 45, 3.2, 0.4, 3.2, 0.18);

        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, slamSpot.x, slamSpot.y + 0.5, slamSpot.z, 26, 2.8, 0.8, 2.8, 0.08);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, slamSpot.x, slamSpot.y + 0.6, slamSpot.z, 38, 2.8, 1.1, 2.8, 0.28);
        world.spawnParticles(ParticleTypes.FLAME, slamSpot.x, slamSpot.y + 0.4, slamSpot.z, 24, 2.4, 0.6, 2.4, 0.14);
        BlockState cSlamGround = world.getBlockState(BlockPos.ofFloored(slamSpot.x, slamSpot.y - 0.5, slamSpot.z));
        if (!cSlamGround.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, cSlamGround),
                    slamSpot.x, slamSpot.y + 0.3, slamSpot.z, 48, 3.4, 0.8, 3.4, 0.24);
        }
        // 28 khối đá/đất 3D giả (FakeDebrisEntity) đúng texture BlockState mặt đất
        spawnFakeDebrisBurst(world, slamSpot, 28, 1.0f, 1.35f);
    }

    // ==================== [V] DOUGH FIST FUSILLADE (16 HIT) ====================
    private static void startV(ServerPlayerEntity player, PlayerMochiState state) {
        if (state.cdV > 0 || state.vActiveTicks > 0 || state.fActive || state.cPhase > 0) return;
        ServerWorld world = player.getEntityWorld();

        state.cdV = PlayerMochiState.MAX_CD_V;
        state.holdingV = true;
        state.vActiveTicks = 1;
        state.vHitsDone = 0;
        state.vCenter = raycastAimGround(player, world, 20.0);
        state.vLockedTarget = null;

        world.playSound(null, state.vCenter.x, state.vCenter.y, state.vCenter.z,
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.65f, 1.65f);
    }

    private static void tickV(ServerPlayerEntity player, ServerWorld world, PlayerMochiState state) {
        int t = state.vActiveTicks;
        state.vActiveTicks++;

        // [V] đứng vững điều khiển mái vòm (chỉ [C] và [F] tự lướt tới)
        player.setVelocity(player.getVelocity().x * 0.25, player.getVelocity().y, player.getVelocity().z * 0.25);
        player.velocityDirty = true;
        state.setPose(PlayerMochiState.POSE_V_CAST, 6);

        // Điều hướng vùng tâm mượt theo tâm ngắm (hoặc khóa dính mục tiêu đang trúng)
        Vec3d aimCenter = raycastAimGround(player, world, 20.0);
        if (state.vLockedTarget != null) {
            Entity lt = world.getEntity(state.vLockedTarget);
            if (lt instanceof LivingEntity le && le.isAlive() && le.distanceTo(player) < 28) {
                aimCenter = le.getEntityPos();
            } else {
                state.vLockedTarget = null;
            }
        }
        state.vCenter = state.vCenter.lerp(aimCenter, 0.22);

        // Pha 1 (0.0s - 0.6s | ticks 1..12): Triệu hồi mái vòm 8 vòng Donut 3D khổng lồ
        if (t <= 12 && t % 2 == 0) {
            int idx = (t / 2) - 1;
            double ang = idx * (Math.PI * 2.0 / 6.0);
            double rad = 6.5 + (idx % 2) * 1.4;
            double h = 5.5 + (idx % 3) * 2.2;
            Vec3d domePos = state.vCenter.add(Math.cos(ang) * rad, h, Math.sin(ang) * rad);
            MochiNetworking.sendVfxAround(world, domePos, 80, new VfxEventPayload(
                    VfxEventPayload.VFX_V_DOME_DONUT,
                    domePos.x, domePos.y, domePos.z,
                    state.vCenter.x, state.vCenter.y + 0.5, state.vCenter.z,
                    1.85f, 38, player.getId(), -1
            ));
        }

        // Pha 2 (ticks 12..76): Mở màn 4 cú đồng loạt -> liên thanh mỗi 4 tick đến 16 Hit
        if (t == 12) {
            for (int i = 0; i < 4; i++) {
                fireVFist(player, world, state, i * (Math.PI * 0.5), 6.8, 7.2, 3.0f, false);
            }
        } else if (t > 12 && t < 76 && (t - 12) % 4 == 0 && state.vHitsDone < 15) {
            double ang = state.vHitsDone * 1.9;
            double rad = 5.2 + (state.vHitsDone % 3) * 1.6;
            double h = 4.2 + (state.vHitsDone % 4) * 1.9;
            fireVFist(player, world, state, ang, rad, h, 3.2f, false);
        }

        // Pha 3 (tick 78): Cú đấm Finisher góc thấp hất văng + miệng hố FakeDebris
        if (t == 78) {
            double ang = Math.toRadians(player.getYaw() + 90);
            fireVFist(player, world, state, ang, 8.5, 2.2, 10.5f, true);
            spawnCraterRing(world, state.vCenter, 18, 4.2);
            sendCameraShake(world, state.vCenter, 48, 1.15f, 14);
            world.playSound(null, state.vCenter.x, state.vCenter.y, state.vCenter.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.7f, 0.55f);
        }

        if (t >= 90) {
            state.vActiveTicks = 0;
            state.holdingV = false;
            state.vLockedTarget = null;
        }
    }

    private static void fireVFist(ServerPlayerEntity player, ServerWorld world, PlayerMochiState state,
                                  double angle, double radius, double height, float dmg, boolean finisher) {
        state.vHitsDone++;
        Vec3d origin = state.vCenter.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
        Vec3d target = state.vCenter.add(0, 0.65, 0);

        MochiNetworking.sendVfxAround(world, state.vCenter, 84, new VfxEventPayload(
                VfxEventPayload.VFX_V_FIST_STRIKE,
                origin.x, origin.y, origin.z,
                target.x, target.y, target.z,
                finisher ? 1.85f : 1.25f, finisher ? 16 : 10, player.getId(), -1
        ));
        MochiNetworking.sendVfxAround(world, state.vCenter, 84, new VfxEventPayload(
                VfxEventPayload.VFX_V_GROUND_SHOCK,
                state.vCenter.x, state.vCenter.y + 0.1, state.vCenter.z,
                0, 0, 0, finisher ? 6.5f : 3.4f, finisher ? 18 : 10, player.getId(), -1
        ));

        sendCameraShake(world, state.vCenter, 36, finisher ? 1.1f : 0.35f, finisher ? 12 : 4);
        world.playSound(null, state.vCenter.x, state.vCenter.y, state.vCenter.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, finisher ? 1.5f : 0.65f,
                finisher ? 0.6f : 1.25f + (state.vHitsDone % 3) * 0.1f);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, target.x, target.y, target.z, finisher ? 36 : 16, 1.5, 0.6, 1.5, 0.22);
        world.spawnParticles(ParticleTypes.CLOUD, target.x, target.y, target.z, finisher ? 38 : 18, 1.8, 0.45, 1.8, 0.11);
        world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.x, target.y + 0.2, target.z, finisher ? 22 : 7, 1.4, 0.4, 1.4, 0.06);
        world.spawnParticles(ParticleTypes.FLAME, target.x, target.y + 0.15, target.z, finisher ? 20 : 6, 1.1, 0.35, 1.1, 0.09);
        BlockState vGround = world.getBlockState(BlockPos.ofFloored(state.vCenter.x, state.vCenter.y - 0.5, state.vCenter.z));
        if (!vGround.isAir()) {
            world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, vGround),
                    target.x, target.y + 0.1, target.z, finisher ? 42 : 16, 1.6, 0.5, 1.6, 0.18);
        }
        spawnFakeDebrisBurst(world, state.vCenter, finisher ? 10 : 2, 0.45f, finisher ? 1.1f : 0.72f);

        for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                Box.of(state.vCenter, 9.0, 6.0, 9.0), ent -> ent != player && ent.isAlive())) {
            e.damage(world, player.getDamageSources().playerAttack(player), dmg);
            if (state.vLockedTarget == null) state.vLockedTarget = e.getUuid();

            if (finisher) {
                Vec3d out = e.getEntityPos().subtract(state.vCenter).normalize().add(0, 0.55, 0).multiply(1.85);
                e.addVelocity(out.x, out.y, out.z);
            } else {
                // Ghìm chặt (Pin / True Stun) kéo nhẹ về tâm để không văng thoát giữa chừng
                Vec3d pull = state.vCenter.subtract(e.getEntityPos()).multiply(0.35);
                e.setVelocity(pull.x, 0.05, pull.z);
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 12, 6, false, false));
            }
            e.velocityDirty = true;
        }
    }

    // ==================== [F] SCORCHING DONUT ====================
    private static void toggleF(ServerPlayerEntity player, PlayerMochiState state, boolean enable) {
        if (enable && !state.fActive) {
            if (state.cdF > 0 || state.cPhase > 0) return;
            state.fActive = true;
            state.cdF = PlayerMochiState.MAX_CD_F;
            ServerWorld world = player.getEntityWorld();
            world.spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.25, player.getZ(),
                    16, 0.65, 0.15, 0.65, 0.08);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.8f, 1.3f);
            // Tự động leo mượt bậc 1 block
            var stepAttr = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (stepAttr != null) stepAttr.setBaseValue(1.1);
        } else if (!enable && state.fActive) {
            state.fActive = false;
            var stepAttr = player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (stepAttr != null) stepAttr.setBaseValue(0.6);
        }
    }

    private static void tickF(ServerPlayerEntity player, ServerWorld world, PlayerMochiState state) {
        Vec3d look = player.getRotationVector();
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        if (flat.lengthSquared() < 0.001) flat = new Vec3d(0, 0, 1);

        double speed = 0.88;
        state.wheelSpinAngle += 0.65f;

        // Đi thẳng trên mặt nước không chìm
        BlockPos feetPos = BlockPos.ofFloored(player.getX(), player.getY() - 0.15, player.getZ());
        FluidState fluidBelow = world.getFluidState(feetPos);
        FluidState fluidAtFeet = world.getFluidState(player.getBlockPos());
        boolean onWater = fluidBelow.isIn(FluidTags.WATER) || fluidAtFeet.isIn(FluidTags.WATER);

        double vy = player.getVelocity().y;
        // Bám tường leo thẳng lên khi bánh xe chạm tường
        if (player.horizontalCollision) {
            vy = 0.44;
            player.fallDistance = 0f;
            world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.4, player.getZ(),
                    10, 0.45, 0.35, 0.45, 0.08);
            world.spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.25, player.getZ(),
                    6, 0.35, 0.25, 0.35, 0.05);
            if (player.age % 2 == 0) {
                MochiNetworking.sendVfxAround(world, player.getEntityPos(), 56, new VfxEventPayload(
                        VfxEventPayload.VFX_F_GROUND_DRIFT,
                        player.getX(), player.getY() + 0.25, player.getZ(),
                        flat.x, 0, flat.z, 1.85f, 12, player.getId(), -1
                ));
            }
        } else if (onWater) {
            vy = fluidAtFeet.isIn(FluidTags.WATER) ? 0.22 : 0.0;
            world.spawnParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 0.15, player.getZ(), 18, 0.85, 0.15, 0.85, 0.16);
            world.spawnParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY() + 0.1, player.getZ(), 10, 0.7, 0.12, 0.7, 0.07);
            world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.25, player.getZ(), 8, 0.6, 0.15, 0.6, 0.06);
            if (player.age % 2 == 0) {
                MochiNetworking.sendVfxAround(world, player.getEntityPos(), 56, new VfxEventPayload(
                        VfxEventPayload.VFX_F_WATER_WAKE,
                        player.getX(), player.getY() + 0.08, player.getZ(),
                        flat.x, 0, flat.z, 2.4f, 14, player.getId(), -1
                ));
            }
        } else if (player.isOnGround()) {
            BlockState below = world.getBlockState(feetPos);
            // Nhiều khói bụi dày bay tung hai bên khi bánh xe lăn
            world.spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(),
                    10, 0.65, 0.22, 0.65, 0.09);
            world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.25, player.getZ(),
                    4, 0.45, 0.2, 0.45, 0.05);
            world.spawnParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.18, player.getZ(),
                    5, 0.45, 0.12, 0.45, 0.04);
            if (!below.isAir()) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, below),
                        player.getX(), player.getY() + 0.15, player.getZ(), 12, 0.55, 0.2, 0.55, 0.1);
                if (player.age % 3 == 0) {
                    Vec3d side = flat.crossProduct(new Vec3d(0, 1, 0)).multiply(world.random.nextBoolean() ? 0.35 : -0.35);
                    world.spawnEntity(new FakeDebrisEntity(world, player.getX(), player.getY() + 0.15, player.getZ(),
                            below, side.add(0, 0.34, 0), 0.42f, 24, 18f));
                }
            }
            if (player.age % 2 == 0) {
                MochiNetworking.sendVfxAround(world, player.getEntityPos(), 56, new VfxEventPayload(
                        VfxEventPayload.VFX_F_GROUND_DRIFT,
                        player.getX(), player.getY() + 0.25, player.getZ(),
                        flat.x, 0, flat.z, 1.75f, 12, player.getId(), -1
                ));
            }
        }

        player.setVelocity(flat.x * speed, vy, flat.z * speed);
        player.velocityDirty = true;

        // Cán qua mob/người chơi gây sát thương nhẹ liên tục và hất đẩy sang hai bên
        if (player.age % 5 == 0) {
            for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class,
                    player.getBoundingBox().expand(1.1), ent -> ent != player && ent.isAlive())) {
                e.damage(world, player.getDamageSources().playerAttack(player), 3.0f);
                Vec3d side = e.getEntityPos().subtract(player.getEntityPos()).normalize().add(0, 0.25, 0).multiply(0.85);
                e.addVelocity(side.x, side.y, side.z);
                e.velocityDirty = true;
            }
        }
    }

    // ==================== HỖ TRỢ ====================
    private static Vec3d getRightHandWorldPos(ServerPlayerEntity player, double forward) {
        Vec3d look = player.getRotationVector().normalize();
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        return player.getEyePos().add(right.multiply(0.65)).add(look.multiply(forward)).add(0, -0.25, 0);
    }

    private static Vec3d raycastAimGround(ServerPlayerEntity player, ServerWorld world, double dist) {
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(player.getRotationVector().normalize().multiply(dist));
        BlockHitResult bhr = world.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return bhr.getType() != HitResult.Type.MISS ? bhr.getPos() : end;
    }

    private static void sendCameraShake(ServerWorld world, Vec3d pos, double radius, float intensity, int ticks) {
        MochiNetworking.sendVfxAround(world, pos, radius, new VfxEventPayload(
                VfxEventPayload.VFX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 0, 0, 0, intensity, ticks, -1, -1
        ));
    }

    private static int getTargetId(ServerWorld world, UUID uuid) {
        if (uuid == null) return -1;
        Entity e = world.getEntity(uuid);
        return e != null ? e.getId() : -1;
    }

    private static void spawnFakeDebrisBurst(ServerWorld world, Vec3d center, int count, float minScale, float maxScale) {
        BlockPos basePos = BlockPos.ofFloored(center.x, center.y - 0.5, center.z);
        BlockState state = world.getBlockState(basePos);
        if (state.isAir()) state = Blocks.DIRT.getDefaultState();
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i) / count + world.random.nextDouble() * 0.4;
            double spd = 0.25 + world.random.nextDouble() * 0.55;
            double up = 0.45 + world.random.nextDouble() * 0.65;
            float scale = minScale + world.random.nextFloat() * (maxScale - minScale);
            FakeDebrisEntity debris = new FakeDebrisEntity(
                    world,
                    center.x + Math.cos(ang) * 0.8,
                    center.y + 0.35,
                    center.z + Math.sin(ang) * 0.8,
                    state,
                    new Vec3d(Math.cos(ang) * spd, up, Math.sin(ang) * spd),
                    scale,
                    42 + world.random.nextInt(26),
                    8f + world.random.nextFloat() * 14f
            );
            world.spawnEntity(debris);
        }
    }

    private static void spawnCraterRing(ServerWorld world, Vec3d center, int count, double radius) {
        BlockPos basePos = BlockPos.ofFloored(center.x, center.y - 0.5, center.z);
        BlockState state = world.getBlockState(basePos);
        if (state.isAir()) state = Blocks.STONE.getDefaultState();
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i) / count;
            double x = center.x + Math.cos(ang) * radius;
            double z = center.z + Math.sin(ang) * radius;
            FakeDebrisEntity debris = new FakeDebrisEntity(
                    world, x, center.y + 0.15, z, state,
                    new Vec3d(Math.cos(ang) * 0.15, 0.32, Math.sin(ang) * 0.15),
                    1.15f, 56, 4.5f
            );
            world.spawnEntity(debris);
        }
    }

    private static double distanceToSegment(Vec3d p, Vec3d a, Vec3d b) {
        Vec3d ab = b.subtract(a);
        double lenSq = ab.lengthSquared();
        if (lenSq < 1e-6) return p.distanceTo(a);
        double t = MathHelper.clamp(p.subtract(a).dotProduct(ab) / lenSq, 0.0, 1.0);
        return p.distanceTo(a.add(ab.multiply(t)));
    }
}
