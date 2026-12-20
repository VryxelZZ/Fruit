package com.mochi.v2.entity;

import com.mochi.v2.MochiV2Mod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

/**
 * Đăng ký các Entity tùy chỉnh của Mochi V2.
 */
public final class ModEntities {
    public static final RegistryKey<EntityType<?>> FAKE_DEBRIS_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, MochiV2Mod.id("fake_debris"));

    public static final EntityType<FakeDebrisEntity> FAKE_DEBRIS = Registry.register(
            Registries.ENTITY_TYPE,
            FAKE_DEBRIS_KEY,
            EntityType.Builder.<FakeDebrisEntity>create(FakeDebrisEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6f, 0.6f)
                    .maxTrackingRange(64)
                    .trackingTickInterval(1)
                    .build(FAKE_DEBRIS_KEY)
    );

    private ModEntities() {}

    public static void register() {
        // Trigger static init
    }
}
