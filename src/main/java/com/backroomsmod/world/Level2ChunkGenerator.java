package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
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
        return !isWall(x, z) && !isHole(x, z) && !isVent(x, z);
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0) return isHole(x, z) ? Blocks.AIR.getDefaultState() : Blocks.BEDROCK.getDefaultState();
        if (y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == CEILING_Y) {
            return (isLamp(x, z) ? ModBlocks.WARNING_LAMP : ModBlocks.PIPE_WALL).getDefaultState();
        }
        if (isWall(x, z)) {
            if ((y == 2 || y == 3) && isExitDoor(x, z)) {
                return ModBlocks.EXIT_DOOR.getDefaultState()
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
