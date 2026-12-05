package com.backroomsmod.entity;

import com.backroomsmod.BackroomsMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    public static final EntityType<StalkerEntity> STALKER = register("stalker",
            EntityType.Builder.create(StalkerEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 2.6f).eyeHeight(2.35f));
    public static final EntityType<HollowEntity> HOLLOW = register("hollow",
            EntityType.Builder.create(HollowEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 2.2f).eyeHeight(2.0f));
    public static final EntityType<SmilerEntity> SMILER = register("smiler",
            EntityType.Builder.create(SmilerEntity::new, SpawnGroup.MONSTER).dimensions(0.8f, 0.8f).eyeHeight(0.4f));
    public static final EntityType<HoundEntity> HOUND = register("hound",
            EntityType.Builder.create(HoundEntity::new, SpawnGroup.MONSTER).dimensions(0.9f, 1.0f).eyeHeight(0.8f));
    public static final EntityType<LurkerEntity> LURKER = register("lurker",
            EntityType.Builder.create(LurkerEntity::new, SpawnGroup.MONSTER).dimensions(0.5f, 2.7f).eyeHeight(2.5f));
    public static final EntityType<PartyGuestEntity> PARTY_GUEST = register("party_guest",
            EntityType.Builder.create(PartyGuestEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.7f));
    public static final EntityType<WandererEntity> WANDERER = register("wanderer",
            EntityType.Builder.create(WandererEntity::new, SpawnGroup.CREATURE).dimensions(0.6f, 1.95f).eyeHeight(1.62f));
    public static final EntityType<NightmareEntity> NIGHTMARE = register("nightmare",
            EntityType.Builder.create(NightmareEntity::new, SpawnGroup.MONSTER).dimensions(0.7f, 2.4f).eyeHeight(2.2f));

    public static final EntityType<PlayerMimicEntity> PLAYER_MIMIC = register("player_mimic",
            EntityType.Builder.create(PlayerMimicEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.8f).eyeHeight(1.62f));
    public static final EntityType<WandererMimicEntity> WANDERER_MIMIC = register("wanderer_mimic",
            EntityType.Builder.create(WandererMimicEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.62f));

    public static final EntityType<CeilingWatcherEntity> CEILING_WATCHER = register("ceiling_watcher",
            EntityType.Builder.create(CeilingWatcherEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 2.2f).eyeHeight(0.3f));
    public static final EntityType<CameraManEntity> CAMERA_MAN = register("camera_man",
            EntityType.Builder.create(CameraManEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.7f));
    public static final EntityType<FacelingEntity> FACELING = register("faceling",
            EntityType.Builder.create(FacelingEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.7f));

    public static final EntityType<CarpetCrawlerEntity> CARPET_CRAWLER = register("carpet_crawler",
            EntityType.Builder.create(CarpetCrawlerEntity::new, SpawnGroup.MONSTER).dimensions(0.9f, 0.5f).eyeHeight(0.3f));
    public static final EntityType<FlickerEntity> FLICKER = register("flicker",
            EntityType.Builder.create(FlickerEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 2.1f).eyeHeight(1.9f));

    public static final EntityType<SwimmerEntity> SWIMMER = register("swimmer",
            EntityType.Builder.create(SwimmerEntity::new, SpawnGroup.MONSTER).dimensions(0.7f, 0.7f).eyeHeight(0.4f));
    public static final EntityType<BellhopEntity> BELLHOP = register("bellhop",
            EntityType.Builder.create(BellhopEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.7f));
    public static final EntityType<LivingMannequinEntity> LIVING_MANNEQUIN = register("living_mannequin",
            EntityType.Builder.create(LivingMannequinEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).eyeHeight(1.7f));

    public static final EntityType<SeatEntity> SEAT = register("seat",
            EntityType.Builder.<SeatEntity>create(SeatEntity::new, SpawnGroup.MISC)
                    .dimensions(0.01f, 0.01f).disableSaving().disableSummon());

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, BackroomsMod.id(name), builder.maxTrackingRange(10).build(name));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(STALKER, StalkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HOLLOW, HollowEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SMILER, SmilerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(HOUND, HoundEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(LURKER, LurkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(PARTY_GUEST, PartyGuestEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(WANDERER, VillagerEntity.createVillagerAttributes());
        FabricDefaultAttributeRegistry.register(NIGHTMARE, NightmareEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(PLAYER_MIMIC, PlayerMimicEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(WANDERER_MIMIC, WandererMimicEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CEILING_WATCHER, CeilingWatcherEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CAMERA_MAN, CameraManEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(FACELING, FacelingEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CARPET_CRAWLER, CarpetCrawlerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(FLICKER, FlickerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SWIMMER, SwimmerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BELLHOP, BellhopEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(LIVING_MANNEQUIN, LivingMannequinEntity.createMannequinAttributes());
    }
}
