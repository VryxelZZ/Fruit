package com.mochi.v2.item;

import com.mochi.v2.state.MochiStateManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;

/**
 * Vật phẩm Trái Mochi V2 (Awakened Dough Fruit).
 * Khi ăn xong sẽ kích hoạt vĩnh viễn năng lực Mochi V2 (đến khi dùng /mochi clear).
 */
public class AwakenedDoughFruitItem extends Item {
    public AwakenedDoughFruitItem(Settings settings) {
        super(settings);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack result = super.finishUsing(stack, world, user);
        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            MochiStateManager.grantFruit(player);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.25f);
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_HONEY_BLOCK_SLIDE, SoundCategory.PLAYERS, 1.0f, 0.8f);
            player.sendMessage(Text.literal("§f§l[Mochi V2] §bBạn đã thức tỉnh §f§lAwakened Dough Fruit§b! Nhấn M1, Z, X, C, V, F để sử dụng."), false);
        }
        return result;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return true;
    }
}
