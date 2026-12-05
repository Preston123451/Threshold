package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.RailBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.RailShape;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Last Train: an underground station that goes on forever. Barrel-vaulted halls of white tile
 * with a green stripe, raised platforms with yellow edges, flooded track beds where the rails
 * run under still water, columns, hanging lanterns, and abandoned trains standing in the dark
 * with their cabin lights still on.
 *
 * Along z every 24 blocks: platform A (lz 0..5), track bed (lz 6..13), platform B (lz 14..19),
 * thick wall (lz 20..23) with arched passages every 16 blocks into the next hall.
 */
public class SubwayChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<SubwayChunkGenerator> CODEC = codecFor(SubwayChunkGenerator::new);

    public static final int PLATFORM_Y = 3;   // platform surface block (walk on y=4)
    private static final int PZ = 24;
    private static final long SEED = 0x5355424AL;

    private static final BlockState TILE = ModBlocks.POOL_TILE.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    public SubwayChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isPlatform(int lz) {
        return lz <= 5 || (lz >= 14 && lz <= 19);
    }

    /** Vaulted ceiling height over this row of the hall. */
    private static int vaultTop(int lz) {
        double d = lz - 9.5;
        return PLATFORM_Y + 4 + (int) Math.sqrt(Math.max(0, 110 - d * d));
    }

    public static boolean isWalkable(int x, int z) {
        int lz = Math.floorMod(z, PZ);
        return isPlatform(lz) && !isColumn(x, lz);
    }

    private static boolean isColumn(int x, int lz) {
        return (lz == 3 || lz == 16) && Math.floorMod(x, 8) == 0;
    }

    /** Train car occupying this track (1 = north track lz 7..9, 2 = south lz 10..12), or 0. */
    private static int train(int x, int lz) {
        int track = lz >= 7 && lz <= 9 ? 1 : lz >= 10 && lz <= 12 ? 2 : 0;
        if (track == 0) return 0;
        int seg = Math.floorDiv(x, 48);
        if (r(seg, track, 1) >= 0.45) return 0;
        int lx = Math.floorMod(x, 48);
        return lx >= 8 && lx <= 39 ? track : 0;
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0) return Blocks.BEDROCK.getDefaultState();
        int lz = Math.floorMod(z, PZ), lx = Math.floorMod(x, 16);
        int hall = Math.floorDiv(z, PZ);

        if (lz >= 20) { // thick dividing wall with arched passages
            boolean arch = lx >= 6 && lx <= 9;
            int archTop = PLATFORM_Y + 3 + (lx == 7 || lx == 8 ? 1 : 0);
            if (arch && y > PLATFORM_Y && y <= archTop) return AIR;
            if (y == PLATFORM_Y) return Blocks.SMOOTH_STONE.getDefaultState();
            if (lz == 20 && lx == 12 && (y == PLATFORM_Y + 1 || y == PLATFORM_Y + 2) && r(Math.floorDiv(x, 16), hall, 2) < 0.12) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == PLATFORM_Y + 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return y <= 20 ? TILE : AIR;
        }

        int top = vaultTop(lz);
        if (y > top + 1) return AIR;
        if (y == top + 1) return TILE;
        if (y == top) return Math.floorMod(x, 6) == 0 && (lz == 9 || lz == 10) ? ModBlocks.POOL_LIGHT.getDefaultState() : TILE;

        if (isPlatform(lz)) {
            if (y < PLATFORM_Y) return Blocks.SMOOTH_STONE.getDefaultState();
            if (y == PLATFORM_Y) return (lz == 5 || lz == 14) ? Blocks.YELLOW_CONCRETE.getDefaultState()
                    : ((x + lz) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE).getDefaultState();
            if (isColumn(x, lz)) return Blocks.QUARTZ_PILLAR.getDefaultState();
            // hanging lanterns along the platform edge
            if ((lz == 4 || lz == 15) && Math.floorMod(x, 8) == 4) {
                if (y == top - 1) return Blocks.CHAIN.getDefaultState();
                if (y == top - 2) return Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);
            }
            if ((lz == 0 || lz == 19) && y == PLATFORM_Y + 3) return Blocks.GREEN_CONCRETE.getDefaultState();
            return AIR;
        }

        // track bed: gravel, rails, shallow flood water, the occasional abandoned train
        int car = train(x, lz);
        if (car != 0) {
            int c0 = car == 1 ? 7 : 10, cl = lz - c0, cx = Math.floorMod(x, 48);
            if (y == 1) return Blocks.GRAVEL.getDefaultState();
            if (y >= 2 && y <= 6) {
                boolean end = cx == 8 || cx == 39 || Math.floorMod(cx - 8, 16) == 15;   // car ends / couplings
                boolean side = cl == 0 || cl == 2;
                if (y == 6) return Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();         // roof
                if (y == 2) return Blocks.GRAY_CONCRETE.getDefaultState();                // undercarriage
                if (side || end) {
                    if (y == 4 && !end && Math.floorMod(cx, 4) != 0) return Blocks.GLASS.getDefaultState(); // windows
                    if (y == 5 && side) return Blocks.RED_CONCRETE.getDefaultState();     // livery stripe
                    return Blocks.WHITE_CONCRETE.getDefaultState();
                }
                if (y == 5 && cl == 1 && Math.floorMod(cx, 4) == 2) return Blocks.SEA_LANTERN.getDefaultState(); // cabin lights
                if (y == 3 && cl == 1 && Math.floorMod(cx, 3) == 0) return Blocks.GRAY_CONCRETE.getDefaultState(); // seats
                return AIR;
            }
            return AIR;
        }
        if (y == 1) return Blocks.GRAVEL.getDefaultState();
        boolean flooded = r(Math.floorDiv(x, 32), hall, 3) < 0.7;
        boolean rail = lz == 8 || lz == 11;
        if (y == 2) {
            if (rail) return Blocks.RAIL.getDefaultState().with(RailBlock.SHAPE, RailShape.EAST_WEST)
                    .with(Properties.WATERLOGGED, flooded);
            return flooded ? Blocks.WATER.getDefaultState() : AIR;
        }
        return AIR;
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Last Train";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
