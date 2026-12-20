package com.mochi.v2.network;

import com.mochi.v2.MochiV2Mod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Gói tin Server -> Client đồng bộ toàn bộ trạng thái Mochi V2 của người chơi để vẽ HUD, Pose Animation & Mixin.
 */
public record PlayerPowerStatePayload(
        int playerEntityId,
        boolean hasFruit,
        int cdZ, int maxCdZ,
        int cdX, int maxCdX,
        int cdC, int maxCdC,
        int cdV, int maxCdV,
        int cdF, int maxCdF,
        int chargeTicksZ, int maxChargeZ,
        int chargeTicksV, int maxChargeV,
        int dodgeCharges, int maxDodgeCharges, int dodgeRechargeTicks,
        boolean wheelTransformed,
        boolean grabLocked,
        boolean invulnerable,
        boolean trueStunned,
        float wheelSpinAngle,
        int activePose
) implements CustomPayload {
    public static final CustomPayload.Id<PlayerPowerStatePayload> ID =
            new CustomPayload.Id<>(MochiV2Mod.id("player_power_state"));

    public static final PacketCodec<RegistryByteBuf, PlayerPowerStatePayload> CODEC =
            PacketCodec.of(PlayerPowerStatePayload::write, PlayerPowerStatePayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(playerEntityId);
        buf.writeBoolean(hasFruit);
        buf.writeVarInt(cdZ); buf.writeVarInt(maxCdZ);
        buf.writeVarInt(cdX); buf.writeVarInt(maxCdX);
        buf.writeVarInt(cdC); buf.writeVarInt(maxCdC);
        buf.writeVarInt(cdV); buf.writeVarInt(maxCdV);
        buf.writeVarInt(cdF); buf.writeVarInt(maxCdF);
        buf.writeVarInt(chargeTicksZ); buf.writeVarInt(maxChargeZ);
        buf.writeVarInt(chargeTicksV); buf.writeVarInt(maxChargeV);
        buf.writeVarInt(dodgeCharges); buf.writeVarInt(maxDodgeCharges); buf.writeVarInt(dodgeRechargeTicks);
        buf.writeBoolean(wheelTransformed);
        buf.writeBoolean(grabLocked);
        buf.writeBoolean(invulnerable);
        buf.writeBoolean(trueStunned);
        buf.writeFloat(wheelSpinAngle);
        buf.writeVarInt(activePose);
    }

    private static PlayerPowerStatePayload read(RegistryByteBuf buf) {
        return new PlayerPowerStatePayload(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readVarInt()
        );
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
