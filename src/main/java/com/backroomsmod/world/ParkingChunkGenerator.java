package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Parking Deep: an endless underground parking garage. Rows of bays with painted lines,
 * abandoned cars (some with the doors still open), concrete pillars, buzzing sodium lamps
 * over the driving lanes, and stairwell doors that never lead upstairs.
 *
 * Along z, every 16 blocks: bays (lz 1-6), driving lane (lz 7-9), bays (lz 10-15), and a
 * pillar line at lz 0 between back-to-back bays.
 */
public class ParkingChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<ParkingChunkGenerator> CODEC = codecFor(ParkingChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    public static final int CEILING_Y = 7;
    private static final long SEED = 0x5041524BL;
    private static final Block[] CAR_COLORS = {
            Blocks.RED_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.GRAY_CONCRETE,
            Blocks.BLACK_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.BROWN_CONCRETE};

    public ParkingChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isPillar(int x, int z) {
        return Math.floorMod(z, 16) == 0 && Math.floorMod(x, 12) == 0;
    }

    private static boolean isBay(int lz) {
        return (lz >= 1 && lz <= 6) || (lz >= 10 && lz <= 15);
    }

    /** Car occupying this column: 0 none, else 1 + color index. Cars are 2 wide, 4 long. */
    private static int car(int x, int z) {
        int lz = Math.floorMod(z, 16);
        if (!isBay(lz)) return 0;
        int lx = Math.floorMod(x, 3);
        if (lx == 0) return 0; // painted line between bays
        int slot = Math.floorDiv(x, 3);
        int row = Math.floorDiv(z, 16) * 2 + (lz <= 6 ? 0 : 1);
        if (r(slot, row, 1) >= 0.3) return 0;
        int depth = lz <= 6 ? lz : 16 - lz; // 1 = wall end, 6 = lane end
        if (depth < 2 || depth > 5) return 0;
        return 1 + (int) (r(slot, row, 2) * CAR_COLORS.length);
    }

    private static boolean isExitDoor(int x, int z) {
        if (!isPillar(x, z)) return false;
        return r(Math.floorDiv(x, 12), Math.floorDiv(z, 16), 3) < 0.05;
    }

    public static boolean isWalkable(int x, int z) {
        return !isPillar(x, z) && car(x, z) == 0;
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        int lz = Math.floorMod(z, 16);
        if (y == CEILING_Y) {
            if (lz == 8 && Math.floorMod(x, 8) == 4) {
                double v = r(Math.floorDiv(x, 8), Math.floorDiv(z, 16), 4);
                if (v < 0.75) return ModBlocks.SODIUM_LAMP.getDefaultState();
            }
            return ModBlocks.CONCRETE_WALL.getDefaultState();
        }
        if (isPillar(x, z)) {
            if ((y == 2 || y == 3) && isExitDoor(x, z)) {
                return ModBlocks.EXIT_DOOR.getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return ModBlocks.CONCRETE_WALL.getDefaultState();
        }
        if (y == FLOOR_Y) {
            boolean line = isBay(lz) && Math.floorMod(x, 3) == 0;
            boolean laneDash = lz == 8 && Math.floorMod(x, 6) < 2;
            return (line || laneDash ? ModBlocks.PAINTED_ASPHALT : ModBlocks.ASPHALT).getDefaultState();
        }
        int car = car(x, z);
        if (car > 0) {
            int depth = lz <= 6 ? lz : 16 - lz;
            BlockState body = CAR_COLORS[car - 1].getDefaultState();
            if (y == 2) return (depth == 2 || depth == 5) && Math.floorMod(x, 3) == 1
                    ? Blocks.BLACK_CONCRETE.getDefaultState() : body; // dark wheel arches
            if (y == 3) return depth == 3 || depth == 4 ? Blocks.BLACK_STAINED_GLASS.getDefaultState() : body;
            if (y == 4 && (depth == 3 || depth == 4)) return body; // roof
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Parking Deep";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
