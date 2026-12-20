package com.mochi.v2.state;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/**
 * Lưu toàn bộ trạng thái chiến đấu, hồi chiêu, tụ lực, biến hình bánh xe,
 * khóa Grab/I-frame và True Stun của từng người chơi trên Server.
 */
public class PlayerMochiState {
    public static final int MAX_CD_Z = 90;    // 4.5s
    public static final int MAX_CD_X = 140;   // 7.0s
    public static final int MAX_CD_C = 220;   // 11.0s
    public static final int MAX_CD_V = 340;   // 17.0s
    public static final int MAX_CD_F = 30;    // 1.5s bật/tắt ngắn

    public static final int MAX_CHARGE_Z = 24; // ~1.2s
    public static final int MAX_CHARGE_V = 80; // ~4.0s
    public static final int MAX_DODGE_CHARGES = 3;
    public static final int DODGE_RECHARGE_DURATION = 160; // 8s / charge

        public static final int POSE_NONE = 0;
    public static final int POSE_M1_RIGHT = 1;
    public static final int POSE_M1_LEFT = 2;
    public static final int POSE_M1_BOTH = 3;
    public static final int POSE_Z_CHARGE = 4;
    public static final int POSE_X_SLAM = 5;
    public static final int POSE_C_SPIN = 6;
    public static final int POSE_V_CAST = 7;

    public int activePose = POSE_NONE;
    public int poseTicks = 0;

    public void setPose(int pose, int ticks) {
        this.activePose = pose;
        this.poseTicks = ticks;
    }

    public boolean hasFruit = false;

    // Cooldowns (ticks)
    public int cdZ, cdX, cdC, cdV, cdF;

    // Elemental Reflex passive (Phản xạ Nguyên tố)
    public int dodgeCharges = MAX_DODGE_CHARGES;
    public int dodgeRechargeTicks = 0;

    // M1 Unstoppable Donuts combo
    public int m1ComboStep = 0;
    public int m1ComboResetTicks = 0;
    public int m1Cooldown = 0;

    // [Z] Missile Jab charging
    public boolean chargingZ = false;
    public int chargeTicksZ = 0;

    // [X] Pastry River 2-hit sequence
    public int xActiveTicks = 0;
    public Vec3d xCenter = Vec3d.ZERO;
    public Vec3d xDir = Vec3d.ZERO;

    // [C] Piercing Clothesline (5-phase state machine)
    public int cPhase = 0; // 0=inactive, 1=wheel dash, 2=grab lock, 3=cyclone spin, 4=vertical slam, 5=impact recover
    public int cTicks = 0;
    public UUID cTargetUuid = null;
    public Vec3d cPivotPos = Vec3d.ZERO;
    public Vec3d cDashDir = Vec3d.ZERO;
    public float cBaseYaw = 0f;

    // [V] Dough Fist Fusillade (3-phase state machine)
    public boolean holdingV = false;
    public int vActiveTicks = 0;
    public int vHitsDone = 0;
    public Vec3d vCenter = Vec3d.ZERO;
    public UUID vLockedTarget = null;

    // [F] Scorching Donut wheel movement
    public boolean fActive = false;
    public float wheelSpinAngle = 0f;

    // True Stun (khi người chơi bị kẻ khác tóm bằng [C] hoặc ghìm bởi [V])
    public int trueStunTicks = 0;
    public Vec3d forcedTargetPos = null;

    public boolean isWheelTransformed() {
        return fActive || cPhase == 1;
    }

    /** Khóa cứng di chuyển Caster trong suốt animation Grab của chiêu [C] (pha 2-5). */
    public boolean isGrabLocked() {
        return cPhase >= 2 && cPhase <= 5;
    }

    /** Miễn nhiễm 100% sát thương (I-frame) cho Caster trong suốt pha Grab của chiêu [C]. */
    public boolean isInvulnerable() {
        return cPhase >= 2 && cPhase <= 5;
    }

    public boolean isTrueStunned() {
        return trueStunTicks > 0;
    }

    public void resetAllSkills() {
        cdZ = cdX = cdC = cdV = cdF = 0;
        chargingZ = false;
        chargeTicksZ = 0;
        xActiveTicks = 0;
        cPhase = 0;
        cTicks = 0;
        cTargetUuid = null;
        holdingV = false;
        vActiveTicks = 0;
        vHitsDone = 0;
        vLockedTarget = null;
        fActive = false;
        trueStunTicks = 0;
        forcedTargetPos = null;
        m1ComboStep = 0;
        m1ComboResetTicks = 0;
        m1Cooldown = 0;
        dodgeCharges = MAX_DODGE_CHARGES;
        dodgeRechargeTicks = 0;
        activePose = POSE_NONE;
        poseTicks = 0;
    }
}
