package com.mochi.v2.client;

import com.mochi.v2.network.PlayerPowerStatePayload;
import com.mochi.v2.network.VfxEventPayload;
import net.minecraft.client.MinecraftClient;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Bộ nhớ trạng thái phía Client:
 *  - Đồng bộ trạng thái của chính người chơi (cho HUD & Mixin khóa input)
 *  - Lưu trạng thái biến hình bánh xe của các người chơi khác (cho PlayerEntityRendererMixin)
 *  - Danh sách hiệu ứng 3D VFX đang sống
 *  - Bộ đếm Camera Shake, FOV Boost và Anime Impact Frame
 */
public final class ClientMochiState {
    public static final class RemoteState {
        public boolean wheelTransformed;
        public float wheelSpinAngle;
        public float prevWheelSpinAngle;
        public boolean grabLocked;
        public boolean invulnerable;
        public boolean trueStunned;
        public int activePose;
    }

    public static final class ActiveVfx {
        public final VfxEventPayload payload;
        public int ageTicks;
        public final int maxTicks;

        public ActiveVfx(VfxEventPayload payload) {
            this.payload = payload;
            this.ageTicks = 0;
            this.maxTicks = Math.max(1, payload.durationTicks());
        }

        public float progress(float tickDelta) {
            return Math.min(1.0f, (ageTicks + tickDelta) / (float) maxTicks);
        }
    }

    public static PlayerPowerStatePayload localState = new PlayerPowerStatePayload(
            -1, false, 0, 90, 0, 140, 0, 220, 0, 340, 0, 30,
            0, 24, 0, 80, 3, 3, 0, false, false, false, false, 0f, 0
    );

    public static final Map<Integer, RemoteState> REMOTE_STATES = new ConcurrentHashMap<>();
    public static final List<ActiveVfx> ACTIVE_VFX = new CopyOnWriteArrayList<>();

    // Camera Shake & Anime Impact Frame
    public static float shakeIntensity = 0f;
    public static int shakeTicks = 0;
    public static int impactFrameTicks = 0;
    public static int cycloneFovTicks = 0;

    private ClientMochiState() {}

    public static void onStatePayload(PlayerPowerStatePayload payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && payload.playerEntityId() == client.player.getId()) {
            localState = payload;
        }
        RemoteState rs = REMOTE_STATES.computeIfAbsent(payload.playerEntityId(), id -> new RemoteState());
        rs.prevWheelSpinAngle = rs.wheelSpinAngle;
        rs.wheelSpinAngle = payload.wheelSpinAngle();
        rs.wheelTransformed = payload.wheelTransformed();
        rs.grabLocked = payload.grabLocked();
        rs.invulnerable = payload.invulnerable();
        rs.trueStunned = payload.trueStunned();
        rs.activePose = payload.activePose();
    }

    public static void onVfxPayload(VfxEventPayload payload) {
        if (payload.type() == VfxEventPayload.VFX_CAMERA_SHAKE) {
            shakeIntensity = Math.max(shakeIntensity, payload.scale());
            shakeTicks = Math.max(shakeTicks, payload.durationTicks());
            return;
        }
        if (payload.type() == VfxEventPayload.VFX_C_SLAM_IMPACT) {
            impactFrameTicks = 3; // Chớp Anime Impact Frame trắng-xanh-đen (2-3 tick)
        }
        if (payload.type() == VfxEventPayload.VFX_C_CYCLONE) {
            cycloneFovTicks = payload.durationTicks();
        }
        ACTIVE_VFX.add(new ActiveVfx(payload));
    }

    public static void tickClient() {
        for (ActiveVfx vfx : ACTIVE_VFX) {
            vfx.ageTicks++;
            if (vfx.ageTicks >= vfx.maxTicks) {
                ACTIVE_VFX.remove(vfx);
            }
        }
        if (shakeTicks > 0) {
            shakeTicks--;
            shakeIntensity *= 0.88f;
            if (shakeTicks == 0) shakeIntensity = 0f;
        }
        if (impactFrameTicks > 0) impactFrameTicks--;
        if (cycloneFovTicks > 0) cycloneFovTicks--;
    }

    public static boolean isWheelTransformed(int entityId) {
        RemoteState rs = REMOTE_STATES.get(entityId);
        return rs != null && rs.wheelTransformed;
    }

    public static int getActivePose(int entityId) {
        RemoteState rs = REMOTE_STATES.get(entityId);
        return rs != null ? rs.activePose : 0;
    }

    public static float getWheelSpinAngle(int entityId, float tickDelta) {
        RemoteState rs = REMOTE_STATES.get(entityId);
        if (rs == null) return 0f;
        return rs.prevWheelSpinAngle + (rs.wheelSpinAngle - rs.prevWheelSpinAngle) * tickDelta;
    }
}
