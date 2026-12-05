package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Every Backrooms level: its dimension, where you can stand, and how its fog looks. */
public enum BackroomsLevel {
    //        id           spawnY                                    walkable                                   fog r,g,b              start end
    LEVEL0("level0", Level0Layout.FLOOR_Y + 1, Level0Layout::isOpen, 0.36f, 0.33f, 0.19f, 3f, 34f),
    LEVEL1("level1", Level1ChunkGenerator.FLOOR_Y + 1, Level1ChunkGenerator::isOpenFloor, 0.17f, 0.18f, 0.21f, 2f, 30f),
    LEVEL2("level2", Level2ChunkGenerator.FLOOR_Y + 1, Level2ChunkGenerator::isWalkable, 0.22f, 0.13f, 0.08f, 1f, 18f),
    POOLROOMS("poolrooms", PoolroomsChunkGenerator.FLOOR_Y + 1, PoolroomsChunkGenerator::isDryFloor, 0.78f, 0.86f, 0.90f, 8f, 64f),
    RUN("run", RunChunkGenerator.FLOOR_Y + 1, RunChunkGenerator::isOpen, 0.30f, 0.03f, 0.03f, 2f, 30f),
    PARKING("parking", ParkingChunkGenerator.FLOOR_Y + 1, ParkingChunkGenerator::isWalkable, 0.24f, 0.15f, 0.06f, 2f, 36f),
    HOTEL("hotel", HotelChunkGenerator.FLOOR_Y + 1, HotelChunkGenerator::isWalkable, 0.16f, 0.06f, 0.05f, 2f, 26f),
    OFFICE("office", OfficeChunkGenerator.FLOOR_Y + 1, OfficeChunkGenerator::isWalkable, 0.30f, 0.31f, 0.28f, 3f, 40f),
    FACILITY("facility", FacilityChunkGenerator.FLOOR_Y + 1, FacilityChunkGenerator::isWalkable, 0.80f, 0.82f, 0.84f, 6f, 60f),
    DRAINED("drained", PoolroomsChunkGenerator.FLOOR_Y + 1, DrainedChunkGenerator::isWalkable, 0.50f, 0.58f, 0.62f, 4f, 48f),
    SUBWAY("subway", SubwayChunkGenerator.PLATFORM_Y + 1, SubwayChunkGenerator::isWalkable, 0.22f, 0.24f, 0.22f, 4f, 44f),
    GREENHOUSE("greenhouse", GreenhouseChunkGenerator.FLOOR_Y + 1, GreenhouseChunkGenerator::isWalkable, 0.78f, 0.86f, 0.70f, 10f, 110f),
    MALL("mall", MallChunkGenerator.FLOOR_Y + 1, MallChunkGenerator::isWalkable, 0.20f, 0.18f, 0.16f, 4f, 56f),
    SCHOOL("school", SchoolChunkGenerator.FLOOR_Y + 1, SchoolChunkGenerator::isWalkable, 0.16f, 0.22f, 0.40f, 8f, 90f),
    END("the_threshold", ThresholdChunkGenerator.SURFACE_Y + 1, ThresholdChunkGenerator::isWalkable, 0.98f, 0.66f, 0.56f, 70f, 420f);

    /** The order you descend through the Backrooms. Level ! leads to THE THRESHOLD, the way out. */
    private static final BackroomsLevel[] ORDER = {LEVEL0, LEVEL1, LEVEL2, PARKING, SUBWAY, HOTEL, OFFICE, MALL, SCHOOL, GREENHOUSE, FACILITY, POOLROOMS, RUN, END};

    /** The next level down, or null if this is the last one (the exit). */
    @Nullable
    public BackroomsLevel next() {
        if (this == DRAINED) return RUN; // the secret level rejoins the path
        for (int i = 0; i < ORDER.length - 1; i++) if (ORDER[i] == this) return ORDER[i + 1];
        return null;
    }

    /** The level above this one (Level 0 for the top). */
    public BackroomsLevel previous() {
        if (this == DRAINED) return POOLROOMS;
        for (int i = 1; i < ORDER.length; i++) if (ORDER[i] == this) return ORDER[i - 1];
        return LEVEL0;
    }

    /** Level number shown on the title card ("!" for the finale). */
    public String number() {
        if (this == RUN) return "!";
        if (this == END) return "∞";
        if (this == DRAINED) return "?";
        for (int i = 0; i < ORDER.length; i++) if (ORDER[i] == this) return Integer.toString(i);
        return "?";
    }

    public interface Walkable {
        boolean test(int x, int z);
    }

    public final String id;
    public final RegistryKey<World> key;
    public final int spawnY;
    private final Walkable walkable;
    public final float fogR, fogG, fogB, fogStart, fogEnd;

    BackroomsLevel(String id, int spawnY, Walkable walkable, float r, float g, float b, float start, float end) {
        this.id = id;
        this.key = RegistryKey.of(RegistryKeys.WORLD, BackroomsMod.id(id));
        this.spawnY = spawnY;
        this.walkable = walkable;
        this.fogR = r;
        this.fogG = g;
        this.fogB = b;
        this.fogStart = start;
        this.fogEnd = end;
    }

    public boolean isWalkable(int x, int z) {
        return walkable.test(x, z);
    }

    /** A random safe place to stand (feet position). */
    public BlockPos findSpawn(Random random) {
        if (this == RUN || this == END) return new BlockPos(0, spawnY, 0);
        for (int attempt = 0; attempt < 500; attempt++) {
            int x = random.nextInt(20000) - 10000;
            int z = random.nextInt(20000) - 10000;
            if (isWalkable(x, z) && isWalkable(x + 1, z) && isWalkable(x, z + 1)) {
                return new BlockPos(x, spawnY, z);
            }
        }
        return new BlockPos(0, spawnY, 0);
    }

    @Nullable
    public static BackroomsLevel of(World world) {
        return byKey(world.getRegistryKey());
    }

    @Nullable
    public static BackroomsLevel byKey(RegistryKey<World> key) {
        for (BackroomsLevel level : values()) {
            if (level.key.equals(key)) return level;
        }
        return null;
    }
}
