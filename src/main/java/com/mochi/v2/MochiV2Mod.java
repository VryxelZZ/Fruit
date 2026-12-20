package com.mochi.v2;

import com.mochi.v2.command.MochiCommand;
import com.mochi.v2.entity.ModEntities;
import com.mochi.v2.item.ModItems;
import com.mochi.v2.network.MochiNetworking;
import com.mochi.v2.state.MochiStateManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entrypoint chính của Mod Trái Mochi V2 (Awakened Dough Fruit).
 * Chạy trên cả Client và Dedicated Server.
 */
public class MochiV2Mod implements ModInitializer {
    public static final String MOD_ID = "mochi_v2";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.register();
        ModEntities.register();
        MochiNetworking.registerCommon();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                MochiCommand.register(dispatcher)
        );

        ServerTickEvents.END_SERVER_TICK.register(MochiStateManager::tickServer);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                MochiStateManager.syncToClient(handler.player)
        );

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                MochiStateManager.removePlayer(handler.player.getUuid())
        );

        LOGGER.info("[Mochi V2] Awakened Dough Fruit đã sẵn sàng cho Minecraft 1.21.11 (Fabric)!");
    }
}
