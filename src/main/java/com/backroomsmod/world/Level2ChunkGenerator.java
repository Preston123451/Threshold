package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.LadderBlock;
import net.minecraft.util.math.Direction;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Level 2: cramped maintenance tunnels. 2-wide corridors between pipe-covered walls, a low
 * ceiling, dim orange warning lamps, steam vents that scald, and the odd hole in the floor
 * that drops you somewhere else entirely.
 */
public class Level2ChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<Level2ChunkGenerator> CODEC = codecFor(Level2ChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    public static final int CEILING_Y = 5;
    private static final int CELL = 3;
    private static final long SEED = 0x4C4556454C32L;

    public Level2ChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean segment(int i, int j, boolean alongZ) {
        return r(i, j, alongZ ? 2 : 3) < 0.42; // below the percolation threshold, so tunnels stay connected
    }

    public static boolean isWall(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (lx == 0 && lz == 0) return true;
        if (lx == 0) return segment(cx, cz, true);
        if (lz == 0) return segment(cx, cz, false);
        return false;
    }

    private static boolean cellSpot(int x, int z, int lxWanted, int lzWanted, int salt, double chance) {
        if (Math.floorMod(x, CELL) != lxWanted || Math.floorMod(z, CELL) != lzWanted) return false;
        return r(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL), salt) < chance;
    }

    public static boolean isHole(int x, int z) {
        return cellSpot(x, z, 1, 1, 7, 0.012);
    }

    public static boolean isVent(int x, int z) {
        return cellSpot(x, z, 2, 2, 8, 0.07);
    }

    private static boolean isLamp(int x, int z) {
        return cellSpot(x, z, 1, 2, 9, 0.22);
    }

    private static boolean isExitDoor(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        if ((lx == 0) == (lz == 0) || !isWall(x, z)) return false;
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        boolean alongZ = lx == 0;
        if (r(cx, cz, alongZ ? 10 : 11) >= 0.02) return false;
        return (alongZ ? lz : lx) == 1 + (int) (r(cx, cz, alongZ ? 12 : 13) * 2);
    }

    public static boolean isWalkable(int x, int z) {
        return boiler(x, z) == null && !isWall(x, z) && !isHole(x, z) && !isVent(x, z);
    }

    // --- landmark: the Boiler Room (33x33, ceiling 14 high) -----------------------------------
    private static int[] boiler(int x, int z) {
        int mx = Math.floorDiv(Math.floorDiv(x, CELL), 16), mz = Math.floorDiv(Math.floorDiv(z, CELL), 16);
        if (r(mx, mz, 40) >= 0.28) return null;
        int x0 = (mx * 16 + 2) * CELL, z0 = (mz * 16 + 2) * CELL;
        if (x < x0 || x > x0 + 33 || z < z0 || z > z0 + 33) return null;
        return new int[]{x0, z0};
    }

    private static BlockState boilerState(int i, int y, int k) {
        BlockState pipe = ModBlocks.PIPE_WALL.getDefaultState(), air = Blocks.AIR.getDefaultState();
        if (y == 0 || y == 15) return Blocks.BEDROCK.getDefaultState();
        if (i == 0 || i == 33 || k == 0 || k == 33) {
            boolean door = (i >= 15 && i <= 18 || k >= 15 && k <= 18) && (y == 2 || y == 3);
            if (y == 1) return ModBlocks.METAL_GRATE.getDefaultState();
            return door ? air : pipe;
        }
        int ii = i - 1, kk = k - 1; // 0..31
        if (y == 14) return ii % 6 == 3 && kk % 6 == 3 ? ModBlocks.WARNING_LAMP.getDefaultState() : pipe;
        if (y == 1) return (ii * 7 + kk * 3) % 23 == 0 ? ModBlocks.STEAM_VENT.getDefaultState() : ModBlocks.METAL_GRATE.getDefaultState();
        // two great copper boilers with banding, domed tops and flue pipes to the ceiling
        for (int[] c : new int[][]{{9, 16}, {22, 16}}) {
            double d = Math.sqrt((ii - c[0]) * (ii - c[0]) + (kk - c[1]) * (kk - c[1]));
            if (y <= 11 && d <= 4.2) return (y == 4 || y == 8 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK).getDefaultState();
            if (y == 12 && d <= 3.2) return Blocks.WAXED_COPPER_BLOCK.getDefaultState();
            if (y >= 13 && d <= 1.0) return pipe;
        }
        if (y == 10 && (kk == 4 || kk == 27)) return pipe;                       // overhead pipe runs
        if (kk == 0 && ii % 8 == 0 && y <= 13) return pipe;                      // risers on the wall
        boolean ring = ii <= 1 || ii >= 30 || kk <= 1 || kk >= 30;
        if (ring && y == 7) return ModBlocks.METAL_GRATE.getDefaultState();     // catwalk
        if (ii == 2 && kk == 15 && y >= 2 && y <= 7) return Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.EAST);
        if (ii == 1 && kk == 15 && y >= 2 && y <= 6) return pipe;               // ladder backing
        if (kk == 31 && ii >= 8 && ii <= 23) {                                   // a bank of roaring furnaces
            if (y == 2) return Blocks.BLAST_FURNACE.getDefaultState().with(AbstractFurnaceBlock.FACING, Direction.NORTH)
                    .with(AbstractFurnaceBlock.LIT, true);
            if (y == 3) return pipe;
        }
        return air;
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        int[] boiler = boiler(x, z);
        if (boiler != null) return boilerState(x - boiler[0], y, z - boiler[1]);
        if (y == 0) return isHole(x, z) ? Blocks.AIR.getDefaultState() : Blocks.BEDROCK.getDefaultState();
        if (y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == CEILING_Y) {
            return (isLamp(x, z) ? ModBlocks.WARNING_LAMP : ModBlocks.PIPE_WALL).getDefaultState();
        }
        if (isWall(x, z)) {
            if ((y == 2 || y == 3) && isExitDoor(x, z)) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return ModBlocks.PIPE_WALL.getDefaultState();
        }
        if (y == FLOOR_Y) {
            if (isHole(x, z)) return Blocks.AIR.getDefaultState();
            return (isVent(x, z) ? ModBlocks.STEAM_VENT : ModBlocks.METAL_GRATE).getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms Level 2 (pipe tunnels)";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
