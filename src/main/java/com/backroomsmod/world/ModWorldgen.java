package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.world.World;

public final class ModWorldgen {
    /** Level 0 dimension. Level JSON lives in data/backrooms/dimension/. */
    public static final RegistryKey<World> LEVEL0 = BackroomsLevel.LEVEL0.key;

    public static void init() {
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("level0"), Level0ChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("level1"), Level1ChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("level2"), Level2ChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("poolrooms"), PoolroomsChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("run"), RunChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("parking"), ParkingChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("hotel"), HotelChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("mall"), MallChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("office"), OfficeChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("subway"), SubwayChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("greenhouse"), GreenhouseChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("facility"), FacilityChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("drained"), DrainedChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("school"), SchoolChunkGenerator.CODEC);
        Registry.register(Registries.CHUNK_GENERATOR, BackroomsMod.id("the_threshold"), ThresholdChunkGenerator.CODEC);
    }

    /** Any Backrooms level (every dimension this mod adds). */
    public static boolean isBackrooms(World world) {
        return world.getRegistryKey().getValue().getNamespace().equals(BackroomsMod.MOD_ID);
    }

    private ModWorldgen() {}
}
