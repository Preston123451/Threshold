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
 * The Poolrooms: bright white tile everywhere, tall ceilings full of light, archways between
 * rooms and still, shallow pools. Nothing hunts here. It's the closest thing to safe.
 */
public class PoolroomsChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<PoolroomsChunkGenerator> CODEC = codecFor(PoolroomsChunkGenerator::new);

    public static final int FLOOR_Y = 4;
    public static final int CEILING_Y = 14;
    private static final int ARCH_TOP = 10;
    private static final int CELL = 16;
    private static final long SEED = 0x504F4F4C53L;

    private enum Wall { NONE, SOLID, ARCH }

    public PoolroomsChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static Wall wall(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (lx < 2 && lz < 2) return Wall.SOLID; // pillar
        boolean alongZ = lx == 0, alongX = lz == 0;
        if (!alongZ && !alongX) return Wall.NONE;
        if (r(cx, cz, alongZ ? 2 : 3) >= 0.45) return Wall.NONE;
        if (r(cx, cz, alongZ ? 4 : 5) < 0.85) {
            int o = 3 + (int) (r(cx, cz, alongZ ? 6 : 7) * 5); // 6-wide arch
            int p = alongZ ? lz : lx;
            if (p >= o && p < o + 6) return Wall.ARCH;
        }
        return Wall.SOLID;
    }

    public static boolean isPool(int x, int z) {
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (r(cx, cz, 8) >= 0.6) return false;
        int x0 = 3 + (int) (r(cx, cz, 9) * 4), z0 = 3 + (int) (r(cx, cz, 10) * 4);
        int w = Math.min(4 + (int) (r(cx, cz, 11) * 6), 14 - x0);
        int d = Math.min(4 + (int) (r(cx, cz, 12) * 6), 14 - z0);
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        return lx >= x0 && lx < x0 + w && lz >= z0 && lz < z0 + d;
    }

    private static boolean isExitDoor(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        if (wall(x, z) != Wall.SOLID || (lx < 2 && lz < 2)) return false;
        boolean alongZ = lx == 0;
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (r(cx, cz, alongZ ? 13 : 14) >= 0.08) return false;
        return (alongZ ? lz : lx) == 2 + (int) (r(cx, cz, alongZ ? 15 : 16) * 12);
    }

    public static boolean isDryFloor(int x, int z) {
        return wall(x, z) == Wall.NONE && !isPool(x, z);
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        BlockState tile = ModBlocks.POOL_TILE.getDefaultState();
        if (y == CEILING_Y) {
            boolean light = Math.floorMod(x, 4) == 2 && Math.floorMod(z, 4) == 2;
            return light ? ModBlocks.POOL_LIGHT.getDefaultState() : tile;
        }
        Wall w = wall(x, z);
        if (w == Wall.SOLID) {
            if ((y == FLOOR_Y + 1 || y == FLOOR_Y + 2) && isExitDoor(x, z)) {
                return ModBlocks.EXIT_DOOR.getDefaultState()
                        .with(ExitDoorBlock.HALF, y == FLOOR_Y + 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return tile;
        }
        if (w == Wall.ARCH) return y <= FLOOR_Y || y > ARCH_TOP ? tile : Blocks.AIR.getDefaultState();
        if (y <= FLOOR_Y) {
            if (isPool(x, z) && y >= 2) return Blocks.WATER.getDefaultState();
            return tile;
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: The Poolrooms";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
