package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVinesBodyBlock;
import net.minecraft.block.CaveVinesHeadBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Overgrowth: an endless greenhouse under a real late-afternoon sun. Glass roofs on white
 * frames, long beds of ferns and flowers, little birch trees, irrigation canals with lily pads,
 * and glowing berry vines hanging from the roof beams. Some panes are broken; the plants got out.
 *
 * Halls 20 wide along x (lz 1..19), separated by low white walls with doorways; a canal down the
 * middle of every hall, beds on either side, a gravel path between bed and canal.
 */
public class GreenhouseChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<GreenhouseChunkGenerator> CODEC = codecFor(GreenhouseChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    private static final int ROOF_Y = 12;
    private static final int PZ = 20;
    private static final long SEED = 0x475245454EL;
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState FRAME = Blocks.WHITE_CONCRETE.getDefaultState();

    public GreenhouseChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isPath(int lz) {
        return lz == 4 || lz == 5 || lz == 15 || lz == 16;
    }

    private static boolean isCanal(int lz) {
        return lz >= 9 && lz <= 11;
    }

    public static boolean isWalkable(int x, int z) {
        int lz = Math.floorMod(z, PZ);
        return isPath(lz) && Math.floorMod(x, 24) != 0;
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0) return Blocks.BEDROCK.getDefaultState();
        int lz = Math.floorMod(z, PZ), lx = Math.floorMod(x, 24);
        int hall = Math.floorDiv(z, PZ);

        // the glass roof on its white frame, with a few panes broken out
        if (y == ROOF_Y) {
            if (lz == 0 || Math.floorMod(x, 4) == 0) return FRAME;
            return r(x, z, 1) < 0.04 ? AIR : Blocks.GLASS.getDefaultState();
        }
        if (y == ROOF_Y + 1 && lz == 0 && Math.floorMod(x, 4) == 0) return FRAME; // ridge cap
        if (y > ROOF_Y) return AIR;

        // dividing wall between halls: low white wall, glass above, doorway every 24
        if (lz == 0) {
            if (y == FLOOR_Y) return Blocks.SMOOTH_STONE.getDefaultState();
            boolean door = lx >= 10 && lx <= 12 && y <= 4;
            if (door) return AIR;
            if (lx == 18 && (y == 2 || y == 3) && r(Math.floorDiv(x, 24), hall, 2) < 0.15) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            if (y <= 3) return FRAME;
            return Math.floorMod(x, 4) == 0 ? FRAME : Blocks.GLASS.getDefaultState();
        }

        // glowing berry vines hanging from the roof beams
        if (Math.floorMod(x, 4) == 0 && !isPath(lz) && !isCanal(lz) && y >= ROOF_Y - 4 && y < ROOF_Y) {
            int len = 1 + (int) (r(x, z, 3) * 4);
            if (r(x, z, 4) < 0.35 && y >= ROOF_Y - len) {
                return y == ROOF_Y - len ? Blocks.CAVE_VINES.getDefaultState().with(CaveVinesHeadBlock.BERRIES, true)
                        : Blocks.CAVE_VINES_PLANT.getDefaultState().with(CaveVinesBodyBlock.BERRIES, r(x, y, 5) < 0.5);
            }
        }

        if (isCanal(lz)) { // irrigation canal with lily pads
            if (y == FLOOR_Y) return lz == 10 ? Blocks.WATER.getDefaultState() : Blocks.STONE_BRICKS.getDefaultState();
            if (y == FLOOR_Y + 1 && lz == 10 && r(x, z, 6) < 0.25) return Blocks.LILY_PAD.getDefaultState();
            return AIR;
        }
        if (isPath(lz)) {
            if (y == FLOOR_Y) return (Math.floorMod(x, 24) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.GRAVEL).getDefaultState();
            if (Math.floorMod(x, 24) == 0 && y == FLOOR_Y + 1) return Blocks.OAK_STAIRS.getDefaultState(); // a bench
            return AIR;
        }
        // planting beds: raised soil edged with stone, ferns, flowers, little birch trees
        if (y == FLOOR_Y) return Blocks.MOSS_BLOCK.getDefaultState();
        boolean edge = lz == 3 || lz == 6 || lz == 8 || lz == 12 || lz == 14 || lz == 17;
        if (y == FLOOR_Y + 1) {
            if (edge) return Blocks.MUD_BRICKS.getDefaultState();
            double v = r(x, z, 7);
            if (v < 0.04) return Blocks.BIRCH_LOG.getDefaultState();
            if (v < 0.30) return Blocks.FERN.getDefaultState();
            if (v < 0.40) return Blocks.SHORT_GRASS.getDefaultState();
            if (v < 0.46) return new BlockState[]{Blocks.ALLIUM.getDefaultState(), Blocks.PINK_TULIP.getDefaultState(),
                    Blocks.CORNFLOWER.getDefaultState(), Blocks.OXEYE_DAISY.getDefaultState(), Blocks.LILY_OF_THE_VALLEY.getDefaultState()}[(int) (r(x, z, 8) * 5)];
            if (v < 0.50) return Blocks.FLOWERING_AZALEA.getDefaultState();
            return AIR;
        }
        // trunks and canopies of the little birches
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int tx = x + dx, tz = z + dz, tlz = Math.floorMod(tz, PZ);
                if (isPath(tlz) || isCanal(tlz) || tlz == 0 || tlz == 3 || tlz == 6 || tlz == 8 || tlz == 12 || tlz == 14 || tlz == 17) continue;
                if (r(tx, tz, 7) >= 0.04) continue;
                if (dx == 0 && dz == 0 && y <= FLOOR_Y + 5) return Blocks.BIRCH_LOG.getDefaultState();
                if (y >= FLOOR_Y + 4 && y <= FLOOR_Y + 7 && Math.abs(dx) + Math.abs(dz) <= (y == FLOOR_Y + 7 ? 1 : 3)) {
                    return Blocks.BIRCH_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
                }
            }
        }
        return AIR;
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Overgrowth";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
