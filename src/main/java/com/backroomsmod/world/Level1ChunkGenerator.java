package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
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
 * Level 1: an endless concrete warehouse. 2x2 pillars on a 12-block grid, occasional thick
 * concrete walls with wide openings, puddles on the floor, stacks of supply crates, sparse lights.
 */
public class Level1ChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<Level1ChunkGenerator> CODEC = codecFor(Level1ChunkGenerator::new);
    public static final RegistryKey<LootTable> LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/level1_crate"));

    public static final int FLOOR_Y = 1;
    public static final int CEILING_Y = 10;
    private static final int CELL = 12;
    private static final long SEED = 0x4C4556454C31L;

    public Level1ChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean segment(int i, int j, boolean alongZ) {
        return r(i, j, alongZ ? 2 : 3) < 0.3;
    }

    /** Start of a 4-wide opening in a wall segment (local offset 2..8), or -1. */
    private static int opening(int i, int j, boolean alongZ) {
        if (r(i, j, alongZ ? 4 : 5) >= 0.75) return -1;
        return 2 + (int) (r(i, j, alongZ ? 6 : 7) * 7);
    }

    public static boolean isWall(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (lx < 2 && lz < 2) return true; // pillar
        if (lx < 2) {
            if (!segment(cx, cz, true)) return false;
            int o = opening(cx, cz, true);
            return !(o >= 0 && lz >= o && lz < o + 4);
        }
        if (lz < 2) {
            if (!segment(cx, cz, false)) return false;
            int o = opening(cx, cz, false);
            return !(o >= 0 && lx >= o && lx < o + 4);
        }
        return false;
    }

    public static boolean isPuddle(int x, int z) {
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (r(cx, cz, 10) >= 0.35) return false;
        double px = cx * CELL + 4 + r(cx, cz, 11) * 5, pz = cz * CELL + 4 + r(cx, cz, 12) * 5;
        double radius = 1.3 + r(cx, cz, 13) * 1.6;
        double dx = x + 0.5 - px, dz = z + 0.5 - pz;
        return dx * dx + dz * dz < radius * radius && !isWall(x, z);
    }

    /** Crate stack position for a cell, or null. */
    private static BlockPos crateStack(int cx, int cz) {
        if (r(cx, cz, 14) >= 0.25) return null;
        int x = cx * CELL + 3 + (int) (r(cx, cz, 15) * 8);
        int z = cz * CELL + 3 + (int) (r(cx, cz, 16) * 8);
        if (isPuddle(x, z) || isWall(x, z)) return null;
        return new BlockPos(x, FLOOR_Y + 1, z);
    }

    private static boolean isExitDoor(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        // Only the outer face of the 2-thick wall, so the door faces an open room.
        boolean alongZ = lx == 0 && lz >= 2;
        boolean alongX = lz == 0 && lx >= 2;
        if (!(alongZ || alongX) || !isWall(x, z)) return false;
        if (r(cx, cz, alongZ ? 17 : 18) >= 0.06) return false;
        int slot = 3 + (int) (r(cx, cz, alongZ ? 19 : 20) * 7);
        return (alongZ ? lz : lx) == slot;
    }

    public static boolean isOpenFloor(int x, int z) {
        if (isWall(x, z) || isPuddle(x, z)) return false;
        BlockPos crate = crateStack(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        return crate == null || crate.getX() != x || crate.getZ() != z;
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == CEILING_Y) {
            int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
            if (lz == 7 && lx >= 6 && lx <= 8) {
                int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
                double v = r(cx, cz, 9);
                if (v < 0.55) return ModBlocks.FLUORESCENT_LIGHT.getDefaultState();
                if (v < 0.7) return ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                        .with(FluorescentLightBlock.LIT, false).with(FluorescentLightBlock.BROKEN, true);
            }
            return ModBlocks.CONCRETE_WALL.getDefaultState();
        }
        if (isWall(x, z)) {
            if ((y == 2 || y == 3) && isExitDoor(x, z)) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return ModBlocks.CONCRETE_WALL.getDefaultState();
        }
        if (y == FLOOR_Y) {
            return isPuddle(x, z) ? Blocks.WATER.getDefaultState() : ModBlocks.CONCRETE_FLOOR.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int cx = Math.floorDiv(startX, CELL) - 1; cx <= Math.floorDiv(startX + 15, CELL); cx++) {
            for (int cz = Math.floorDiv(startZ, CELL) - 1; cz <= Math.floorDiv(startZ + 15, CELL); cz++) {
                BlockPos base = crateStack(cx, cz);
                if (base == null || base.getX() < startX || base.getX() >= startX + 16
                        || base.getZ() < startZ || base.getZ() >= startZ + 16) continue;
                int height = 1 + random.nextInt(3);
                for (int i = 0; i < height; i++) {
                    placeContainer(world, base.up(i), i == 0 ? supplyCrate(random) : ModBlocks.SUPPLY_CRATE, Direction.Type.HORIZONTAL.random(random),
                            i == 0 && random.nextFloat() < 0.5f ? LOOT : null, random);
                }
            }
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms Level 1 (warehouse)";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
