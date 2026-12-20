package com.mochi.v2.network;

import com.mochi.v2.MochiV2Mod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Gói tin Server -> Client kích hoạt hiệu ứng đồ họa Hybrid 3D VFX tại Client.
 * Sử dụng một enum ID gọn nhẹ để dễ bảo trì và mở rộng.
 */
public record VfxEventPayload(
        int type,
        double x, double y, double z,
        double tx, double ty, double tz,
        float scale,
        int durationTicks,
        int entityId,
        int targetEntityId
) implements CustomPayload {
    public static final int VFX_M1_DONUT_PUNCH = 1;     // Vòng donut 3D + nắm đấm Haki dài 12-15 block
    public static final int VFX_Z_CHARGE_ORB = 2;       // Cầu bột mochi trắng gợn sóng quanh tay phải
    public static final int VFX_Z_EXPLOSION = 3;        // Nổ cầu lửa 3D vàng-cam-đỏ + vũng bột trắng
    public static final int VFX_X_PASTRY_WAVE = 4;      // Hồ bột mochi + cột sóng bột
    public static final int VFX_X_MOCHI_SPIKES = 5;     // Gai bột mochi trắng đâm tua tủa lên trời
    public static final int VFX_C_TETHER = 6;           // Sợi dây bột mochi trắng dẻo dài 4-6 block
    public static final int VFX_C_CYCLONE = 7;          // Lốc xoáy gió 3D đồng tâm + camera FOV boost
    public static final int VFX_C_SLAM_IMPACT = 8;      // Anime Impact Frame + Sét Haki + Sóng xung kích
    public static final int VFX_V_DOME_DONUT = 9;       // Mái vòm Donut khổng lồ trên không
    public static final int VFX_V_FIST_STRIKE = 10;     // Nắm đấm Haki giáng xuống từ mái vòm
    public static final int VFX_V_GROUND_SHOCK = 11;    // Vòng sóng áp lực trắng bẹt sát đất
    public static final int VFX_F_WATER_WAKE = 12;      // Dải sóng bọt trắng rẽ nước
    public static final int VFX_F_GROUND_DRIFT = 13;    // Vệt gió lưỡi liềm & bụi địa hình
    public static final int VFX_ELEMENTAL_DODGE = 14;   // Chớp lớp bột trắng né đòn
    public static final int VFX_CAMERA_SHAKE = 15;      // Rung camera (scale = cường độ)

    public static final CustomPayload.Id<VfxEventPayload> ID =
            new CustomPayload.Id<>(MochiV2Mod.id("vfx_event"));

    public static final PacketCodec<RegistryByteBuf, VfxEventPayload> CODEC =
            PacketCodec.of(VfxEventPayload::write, VfxEventPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(type);
        buf.writeDouble(x); buf.writeDouble(y); buf.writeDouble(z);
        buf.writeDouble(tx); buf.writeDouble(ty); buf.writeDouble(tz);
        buf.writeFloat(scale);
        buf.writeVarInt(durationTicks);
        buf.writeVarInt(entityId);
        buf.writeVarInt(targetEntityId);
    }

    private static VfxEventPayload read(RegistryByteBuf buf) {
        return new VfxEventPayload(
                buf.readVarInt(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
