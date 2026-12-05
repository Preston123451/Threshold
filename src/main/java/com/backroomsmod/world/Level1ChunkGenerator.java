package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.enums.SlabType;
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
        return r(i, j, alongZ ? 2 : 3) < 0.55; // mostly walled: rooms, not a field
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

    // --- landmarks: Storage Aisles and the Container Yard ----------------------------------------
    private static final int AISLES = 0, CONTAINERS = 1, LM_SIZE = 36;

    /** {kind, x0, z0} if inside a landmark (3x3 cells within each 6x6-cell block), else null. */
    private static int[] landmark(int x, int z) {
        int mx = Math.floorDiv(Math.floorDiv(x, CELL), 6), mz = Math.floorDiv(Math.floorDiv(z, CELL), 6);
        if (r(mx, mz, 30) >= 0.5) return null;
        int x0 = (mx * 6 + 1) * CELL, z0 = (mz * 6 + 1) * CELL;
        if (x < x0 || x >= x0 + LM_SIZE || z < z0 || z >= z0 + LM_SIZE) return null;
        return new int[]{r(mx, mz, 31) < 0.5 ? AISLES : CONTAINERS, x0, z0};
    }

    private static final Block[][] CONTAINER_COLORS = {
            {Blocks.RED_CONCRETE, Blocks.RED_TERRACOTTA}, {Blocks.BLUE_CONCRETE, Blocks.BLUE_TERRACOTTA},
            {Blocks.GREEN_CONCRETE, Blocks.GREEN_TERRACOTTA}, {Blocks.ORANGE_CONCRETE, Blocks.ORANGE_TERRACOTTA},
            {Blocks.CYAN_CONCRETE, Blocks.CYAN_TERRACOTTA}, {Blocks.BROWN_CONCRETE, Blocks.BROWN_TERRACOTTA},
            {Blocks.GRAY_CONCRETE, Blocks.GRAY_TERRACOTTA}};

    private static BlockState landmarkState(int kind, int i, int y, int k, int x, int z) {
        if (y > FLOOR_Y && y < CEILING_Y && Math.floorMod(x, CELL) < 2 && Math.floorMod(z, CELL) < 2) {
            return ModBlocks.CONCRETE_WALL.getDefaultState(); // keep the structural pillars
        }
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == FLOOR_Y) return ModBlocks.CONCRETE_FLOOR.getDefaultState();
        if (kind == AISLES) {
            if (y == CEILING_Y) return k % 6 == 4 && i % 4 == 2 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                    : ModBlocks.CONCRETE_WALL.getDefaultState();
            boolean rack = (k % 6 == 1 || k % 6 == 2) && !(i % 18 == 8 || i % 18 == 9);
            if (!rack) return Blocks.AIR.getDefaultState();
            if (i % 4 == 0) return y <= 9 ? Blocks.STRIPPED_SPRUCE_LOG.getDefaultState() : Blocks.AIR.getDefaultState();
            if (y == 3 || y == 6 || y == 9) return Blocks.SPRUCE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
            if (y == 2 || y == 4 || y == 7) { // stock on the shelves
                double v = r(x * 3 + y, z, 32);
                if (v < 0.3) return ModBlocks.SUPPLY_CRATE.getDefaultState();
                if (v < 0.5) return Blocks.BARREL.getDefaultState();
                if (v < 0.58) return Blocks.COMPOSTER.getDefaultState();
            }
            return Blocks.AIR.getDefaultState();
        }
        // Container yard: rows of shipping containers, ribbed, some stacked, some with doors open.
        if (y == CEILING_Y) return i % 10 == 9 && k % 6 == 0 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                : ModBlocks.CONCRETE_WALL.getDefaultState();
        int ui = i / 10, uk = k / 6, li = i % 10, lk = k % 6;
        if (li > 7 || lk < 1 || lk > 3) return Blocks.AIR.getDefaultState();
        int ux = Math.floorDiv(x, 10), uz = Math.floorDiv(z, 6);
        if (r(ux, uz, 33) >= 0.75) return Blocks.AIR.getDefaultState();
        int levels = r(ux, uz, 34) < 0.45 ? 2 : 1;
        int top = FLOOR_Y + 3 * levels;
        if (y > top) return Blocks.AIR.getDefaultState();
        Block[] color = CONTAINER_COLORS[(int) (r(ux, uz, 35) * CONTAINER_COLORS.length)];
        boolean open = r(ux, uz, 36) < 0.3 && y <= FLOOR_Y + 3;
        boolean shell = li == 0 || lk == 1 || lk == 3 || y == FLOOR_Y + 3 || y == top || (y - FLOOR_Y) % 3 == 0;
        if (open && li == 7) return Blocks.AIR.getDefaultState();            // doors swung open
        if (open && !shell) return Blocks.AIR.getDefaultState();             // hollow inside
        return (i % 2 == 0 ? color[0] : color[1]).getDefaultState();
    }

    public static boolean isOpenFloor(int x, int z) {
        if (landmark(x, z) != null) return false;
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
        int[] lm = landmark(x, z);
        if (lm != null) return landmarkState(lm[0], x - lm[1], y, z - lm[2], x, z);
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
                if (base != null && landmark(base.getX(), base.getZ()) != null) continue;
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
