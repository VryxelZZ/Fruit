package com.mochi.v2.item;

import com.mochi.v2.MochiV2Mod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Rarity;

/**
 * Đăng ký vật phẩm Awakened Dough Fruit.
 */
public final class ModItems {
    public static final RegistryKey<Item> AWAKENED_DOUGH_FRUIT_KEY =
            RegistryKey.of(RegistryKeys.ITEM, MochiV2Mod.id("awakened_dough_fruit"));

    public static final Item AWAKENED_DOUGH_FRUIT = Registry.register(
            Registries.ITEM,
            AWAKENED_DOUGH_FRUIT_KEY,
            new AwakenedDoughFruitItem(new Item.Settings()
                    .registryKey(AWAKENED_DOUGH_FRUIT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .food(new FoodComponent.Builder()
                            .nutrition(4)
                            .saturationModifier(0.6f)
                            .alwaysEdible()
                            .build()))
    );

    private ModItems() {}

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries ->
                entries.add(AWAKENED_DOUGH_FRUIT)
        );
    }
}
