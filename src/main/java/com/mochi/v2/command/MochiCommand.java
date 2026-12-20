package com.mochi.v2.command;

import com.mochi.v2.item.ModItems;
import com.mochi.v2.state.MochiStateManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Lệnh test nhanh:
 *  - /mochi give  : Tặng 1 Trái Mochi V2 vào túi đồ
 *  - /mochi clear : Gỡ bỏ năng lực Mochi V2 và reset mọi trạng thái/cooldown
 */
public final class MochiCommand {
    private MochiCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("mochi")
                .then(CommandManager.literal("give")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ItemStack stack = new ItemStack(ModItems.AWAKENED_DOUGH_FRUIT);
                            if (!player.getInventory().insertStack(stack)) {
                                player.dropItem(stack, false);
                            }
                            player.sendMessage(Text.literal("§f[Mochi V2] §aĐã nhận Trái Mochi V2! Hãy ăn để kích hoạt."), false);
                            return 1;
                        }))
                .then(CommandManager.literal("clear")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            MochiStateManager.clearFruit(player);
                            player.sendMessage(Text.literal("§f[Mochi V2] §cĐã xóa năng lực Awakened Dough Fruit."), false);
                            return 1;
                        }))
        );
    }
}
