package com.backroomsmod.test;

import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.world.BackroomsLevel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import com.backroomsmod.world.*;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;

import java.util.HashSet;
import java.util.Set;

/**
 * Headless checks (./gradlew runGametest). The test server only creates the overworld, so the
 * levels are checked through their registered dimension + chunk generator.
 */
public class ThresholdGameTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyLevelHasASafeSpawn(TestContext ctx) {
        var registries = ctx.getWorld().getRegistryManager();
        for (BackroomsLevel level : BackroomsLevel.values()) {
            if (!registries.get(RegistryKeys.DIMENSION_TYPE).containsId(level.key.getValue()))
                throw new GameTestException("dimension type not loaded: " + level.id);
            var biome = registries.get(RegistryKeys.BIOME)
                    .getEntry(RegistryKey.of(RegistryKeys.BIOME, level.key.getValue()))
                    .orElseThrow(() -> new GameTestException("biome not loaded: " + level.id));
            ChunkGenerator generator = switch (level) {
                case LEVEL0 -> new Level0ChunkGenerator(biome);
                case LEVEL1 -> new Level1ChunkGenerator(biome);
                case LEVEL2 -> new Level2ChunkGenerator(biome);
                case PARKING -> new ParkingChunkGenerator(biome);
                case HOTEL -> new HotelChunkGenerator(biome);
                case POOLROOMS -> new PoolroomsChunkGenerator(biome);
                case RUN -> new RunChunkGenerator(biome);
                case MALL -> new MallChunkGenerator(biome);
                case SCHOOL -> new SchoolChunkGenerator(biome);
                case END -> new ThresholdChunkGenerator(biome);
                case OFFICE -> new OfficeChunkGenerator(biome);
                case FACILITY -> new FacilityChunkGenerator(biome);
                case DRAINED -> new DrainedChunkGenerator(biome);
                case SUBWAY -> new SubwayChunkGenerator(biome);
                case GREENHOUSE -> new GreenhouseChunkGenerator(biome);
            };
            for (int seed = 0; seed < 20; seed++) {
                BlockPos spawn = level.findSpawn(Random.create(seed));
                VerticalBlockSample column = generator
                        .getColumnSample(spawn.getX(), spawn.getZ(), ctx.getWorld(), null);
                if (!column.getState(spawn.getY() - 1).isOpaque())
                    throw new GameTestException(level.id + ": no floor under spawn " + spawn);
                if (!column.getState(spawn.getY()).isAir() || !column.getState(spawn.getY() + 1).isAir())
                    throw new GameTestException(level.id + ": spawn " + spawn + " is inside " + column.getState(spawn.getY()));
            }
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void levelsGoInOrderAndEndInTheExit(TestContext ctx) {
        Set<BackroomsLevel> seen = new HashSet<>();
        BackroomsLevel level = BackroomsLevel.LEVEL0;
        while (level != null) {
            if (!seen.add(level)) throw new GameTestException("level order loops at " + level.id);
            if (level.next() == null && level != BackroomsLevel.END) throw new GameTestException("order must end at THE THRESHOLD");
            level = level.next();
        }
        if (seen.size() != BackroomsLevel.values().length - 1 || seen.contains(BackroomsLevel.DRAINED)) // Drained is the secret one
            throw new GameTestException("main path should reach every level except the secret one: " + seen);
        if (BackroomsLevel.DRAINED.next() != BackroomsLevel.RUN) throw new GameTestException("Drained must lead on to Level !");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyEntityCanBeSpawned(TestContext ctx) {
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            if (!Registries.ENTITY_TYPE.getId(type).getNamespace().equals("threshold") || type == ModEntities.SEAT) continue;
            var entity = ctx.spawnEntity(type, 1, 2, 1);
            if (entity == null) throw new GameTestException("could not spawn " + type);
            entity.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ranksAndContractsMakeSense(TestContext ctx) {
        int last = -1;
        for (int xp = 0; xp <= 80; xp++) {
            int r = com.backroomsmod.company.Ranks.rankFor(xp);
            if (r < last) throw new GameTestException("rank went down at xp " + xp);
            last = r;
        }
        if (last != com.backroomsmod.company.Ranks.MAX) throw new GameTestException("max rank not reachable");
        if (com.backroomsmod.company.Ranks.offers(0).size() >= com.backroomsmod.company.Ranks.offers(4).size())
            throw new GameTestException("higher ranks should unlock more stock");
        String text = com.backroomsmod.company.Contracts.describe("film", "hound", 1).getString();
        if (text.isBlank()) throw new GameTestException("contract text empty");
        ctx.complete();
    }
}
