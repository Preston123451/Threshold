package com.backroomsmod.entity;

import com.backroomsmod.BackroomsMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    public static final EntityType<StalkerEntity> STALKER = Registry.register(Registries.ENTITY_TYPE,
            BackroomsMod.id("stalker"),
            EntityType.Builder.create(StalkerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6f, 2.6f)
                    .eyeHeight(2.35f)
                    .maxTrackingRange(10)
                    .build("stalker"));

    public static final EntityType<HollowEntity> HOLLOW = Registry.register(Registries.ENTITY_TYPE,
            BackroomsMod.id("hollow"),
            EntityType.Builder.create(HollowEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6f, 2.2f)
                    .eyeHeight(2.0f)
                    .maxTrackingRange(10)
                    .build("hollow"));

    public static final EntityType<SeatEntity> SEAT = Registry.register(Registries.ENTITY_TYPE,
            BackroomsMod.id("seat"),
            EntityType.Builder.<SeatEntity>create(SeatEntity::new, SpawnGroup.MISC)
                    .dimensions(0.01f, 0.01f)
                    .disableSaving()
                    .disableSummon()
                    .maxTrackingRange(10)
                    .build("seat"));

    public static void init() {
        FabricDefaultAttributeRegistry.register(STALKER, StalkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HOLLOW, HollowEntity.createAttributes());
    }
}
