package com.mochi.v2.state;

import com.mochi.v2.network.MochiNetworking;
import com.mochi.v2.network.PlayerPowerStatePayload;
import com.mochi.v2.skill.MochiSkillHandler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Quản lý trạng thái Mochi V2 cho tất cả người chơi trên Server và tick mỗi game tick.
 */
public final class MochiStateManager {
    private static final Map<UUID, PlayerMochiState> STATES = new ConcurrentHashMap<>();

    private MochiStateManager() {}

    public static PlayerMochiState get(UUID uuid) {
        return STATES.computeIfAbsent(uuid, k -> new PlayerMochiState());
    }

    public static PlayerMochiState get(ServerPlayerEntity player) {
        return get(player.getUuid());
    }

    public static void removePlayer(UUID uuid) {
        STATES.remove(uuid);
    }

    public static void grantFruit(ServerPlayerEntity player) {
        PlayerMochiState state = get(player);
        state.hasFruit = true;
        state.resetAllSkills();
        syncToClient(player);
    }

    public static void clearFruit(ServerPlayerEntity player) {
        PlayerMochiState state = get(player);
        state.hasFruit = false;
        state.resetAllSkills();
        syncToClient(player);
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerMochiState state = get(player);

            // True stun tick (áp dụng cả cho người chơi không có trái nếu bị tóm)
            if (state.trueStunTicks > 0) {
                state.trueStunTicks--;
                if (state.forcedTargetPos != null) {
                    player.requestTeleport(state.forcedTargetPos.x, state.forcedTargetPos.y, state.forcedTargetPos.z);
                    player.setVelocity(0, 0, 0);
                    player.velocityDirty = true;
                }
                if (state.trueStunTicks == 0) {
                    state.forcedTargetPos = null;
                }
            }

            if (!state.hasFruit && !state.isTrueStunned()) {
                continue;
            }

            // Giảm cooldown
            if (state.cdZ > 0) state.cdZ--;
            if (state.cdX > 0) state.cdX--;
            if (state.cdC > 0) state.cdC--;
            if (state.cdV > 0) state.cdV--;
            if (state.cdF > 0) state.cdF--;
            if (state.m1Cooldown > 0) state.m1Cooldown--;
            if (state.poseTicks > 0) {
                state.poseTicks--;
                if (state.poseTicks == 0) state.activePose = PlayerMochiState.POSE_NONE;
            }

            if (state.m1ComboResetTicks > 0) {
                state.m1ComboResetTicks--;
                if (state.m1ComboResetTicks == 0) state.m1ComboStep = 0;
            }

            // Hồi lượt né Elemental Reflex
            if (state.dodgeCharges < PlayerMochiState.MAX_DODGE_CHARGES) {
                state.dodgeRechargeTicks++;
                if (state.dodgeRechargeTicks >= PlayerMochiState.DODGE_RECHARGE_DURATION) {
                    state.dodgeRechargeTicks = 0;
                    state.dodgeCharges++;
                }
            } else {
                state.dodgeRechargeTicks = 0;
            }

            // Tick logic các chiêu đang chạy (Z tụ lực, X 2 nhịp, C 5 pha, V 16 hit, F lăn xe)
            MochiSkillHandler.tickActiveSkills(player, state);

            // Đồng bộ trạng thái sang Client mỗi tick khi đang có hành động, hoặc mỗi 5 tick khi rảnh
            if (player.age % 2 == 0 || state.isWheelTransformed() || state.isGrabLocked() || state.chargingZ || state.vActiveTicks > 0) {
                syncToClient(player);
            }
        }
    }

    public static void syncToClient(ServerPlayerEntity player) {
        PlayerMochiState s = get(player);
        PlayerPowerStatePayload payload = new PlayerPowerStatePayload(
                player.getId(),
                s.hasFruit,
                s.cdZ, PlayerMochiState.MAX_CD_Z,
                s.cdX, PlayerMochiState.MAX_CD_X,
                s.cdC, PlayerMochiState.MAX_CD_C,
                s.cdV, PlayerMochiState.MAX_CD_V,
                s.cdF, PlayerMochiState.MAX_CD_F,
                s.chargeTicksZ, PlayerMochiState.MAX_CHARGE_Z,
                s.vActiveTicks, PlayerMochiState.MAX_CHARGE_V,
                s.dodgeCharges, PlayerMochiState.MAX_DODGE_CHARGES, s.dodgeRechargeTicks,
                s.isWheelTransformed(),
                s.isGrabLocked(),
                s.isInvulnerable(),
                s.isTrueStunned(),
                s.wheelSpinAngle,
                s.activePose
        );
        MochiNetworking.sendStateAround(player, payload);
    }
}
