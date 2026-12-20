package com.mochi.v2.network;

import com.mochi.v2.skill.MochiSkillHandler;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Đăng ký các CustomPayload theo chuẩn Fabric Networking 1.21.11.
 */
public final class MochiNetworking {
    private MochiNetworking() {}

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(SkillActionPayload.ID, SkillActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PlayerPowerStatePayload.ID, PlayerPowerStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VfxEventPayload.ID, VfxEventPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SkillActionPayload.ID, (payload, context) ->
                context.server().execute(() ->
                        MochiSkillHandler.handleAction(context.player(), payload.actionId(), payload.pressed())
                )
        );
    }

    public static void sendVfxAround(ServerWorld world, Vec3d pos, double radius, VfxEventPayload payload) {
        for (ServerPlayerEntity tracking : PlayerLookup.around(world, pos, radius)) {
            ServerPlayNetworking.send(tracking, payload);
        }
    }

    public static void sendStateAround(ServerPlayerEntity source, PlayerPowerStatePayload payload) {
        ServerPlayNetworking.send(source, payload);
        for (ServerPlayerEntity tracking : PlayerLookup.tracking(source)) {
            if (!tracking.getUuid().equals(source.getUuid())) {
                ServerPlayNetworking.send(tracking, payload);
            }
        }
    }
}
