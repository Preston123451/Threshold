package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Drained — the secret level under the Grand Natatorium's drain. The Poolrooms, emptied:
 * bone-dry pools, stained tile, most of the lights dead, a few last puddles. Employees who
 * found it left caches of their best gear in the deep ends. Its doors lead on to Level !.
 */
public class DrainedChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<DrainedChunkGenerator> CODEC = codecFor(DrainedChunkGenerator::new);
    public static final RegistryKey<LootTable> CACHE_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/drained_cache"));
    private static final long SEED = 0x445241494EL;

    private final PoolroomsChunkGenerator layout;

    public DrainedChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
        this.layout = new PoolroomsChunkGenerator(biome);
    }

    public static boolean isWalkable(int x, int z) {
        return PoolroomsChunkGenerator.isDryFloor(x, z);
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        BlockState s = layout.stateAt(x, y, z);
        if (s.isOf(Blocks.WATER)) {
            // a last shallow puddle at the very bottom of some pools
            boolean puddle = y == 2 && LayoutHash.rand(SEED, x / 4, z / 4, 1) < 0.15;
            return puddle ? Blocks.WATER.getDefaultState() : Blocks.AIR.getDefaultState();
        }
        if (s.isOf(ModBlocks.POOL_LIGHT)) {
            return LayoutHash.rand(SEED, x, z, 2 + y) < 0.15 ? s : ModBlocks.POOL_TILE.getDefaultState();
        }
        if (s.isOf(ModBlocks.POOL_TILE) && LayoutHash.rand(SEED, x * 7 + y, z, 3) < 0.04) {
            return Blocks.LIGHT_BLUE_TERRACOTTA.getDefaultState(); // stained, discoloured tile
        }
        return s;
    }

    /** Caches of gear in the dry pools. */
    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int dx = 0; dx < 16; dx += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                int x = startX + dx + random.nextInt(4), z = startZ + dz + random.nextInt(4);
                BlockPos floor = new BlockPos(x, 2, z);
                if (random.nextFloat() < 0.06f && world.getBlockState(floor).isAir()
                        && world.getBlockState(floor.down()).isOf(ModBlocks.POOL_TILE) && world.getBlockState(floor.up()).isAir()) {
                    placeContainer(world, floor, supplyCrate(random), Direction.Type.HORIZONTAL.random(random), CACHE_LOOT, random);
                }
            }
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Drained";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
