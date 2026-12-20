package com.mochi.v2.network;

import com.mochi.v2.MochiV2Mod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Gói tin Client -> Server gửi hành động kỹ năng (M1, Z, X, C, V, F).
 */
public record SkillActionPayload(int actionId, boolean pressed) implements CustomPayload {
    public static final int ACTION_M1 = 0;
    public static final int ACTION_Z = 1;
    public static final int ACTION_X = 2;
    public static final int ACTION_C = 3;
    public static final int ACTION_V = 4;
    public static final int ACTION_F = 5;

    public static final CustomPayload.Id<SkillActionPayload> ID =
            new CustomPayload.Id<>(MochiV2Mod.id("skill_action"));

    public static final PacketCodec<RegistryByteBuf, SkillActionPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.VAR_INT, SkillActionPayload::actionId,
                    PacketCodecs.BOOLEAN, SkillActionPayload::pressed,
                    SkillActionPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
