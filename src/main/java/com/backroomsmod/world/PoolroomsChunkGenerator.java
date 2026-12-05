package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * The Poolrooms. White tile rooms joined by vaulted, arched tunnels through thick walls.
 * Rooms come in kinds: pillar pools with stepping-stone columns under round skylights,
 * terraced rooms with shallow water and stairs up to a ledge under a coffered ceiling, dry
 * rooms with sunken pools, and fountain rooms. Every so often a Grand Natatorium opens up:
 * a vast hall with a deep pool, walls studded with lights, balconies, a water slide and a
 * playground nobody plays on.
 */
public class PoolroomsChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<PoolroomsChunkGenerator> CODEC = codecFor(PoolroomsChunkGenerator::new);

    public static final int FLOOR_Y = 4;        // walking surface is y=5
    public static final int CEILING_Y = 13;
    private static final int ROOF_Y = 15;
    private static final int CELL = 16;
    private static final int BAND = 3;          // wall thickness
    private static final long SEED = 0x504F4F4C53L;

    // Grand Natatorium: occupies cells 1-3 of a 6x6-cell macro block (if chosen).
    private static final int MACRO = 6;
    private static final int HALL_CEILING = 29, HALL_ROOF = 30;

    private enum Kind { PILLAR_POOL, TERRACE, SUNKEN, FOUNTAIN }

    private static final BlockState TILE = ModBlocks.POOL_TILE.getDefaultState();
    private static final BlockState LIGHT = ModBlocks.POOL_LIGHT.getDefaultState();
    private static final BlockState WATER = Blocks.WATER.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    public PoolroomsChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    // --- layout queries -------------------------------------------------------------------------

    private static Kind kind(int cx, int cz) {
        double v = r(cx, cz, 1);
        return v < 0.35 ? Kind.PILLAR_POOL : v < 0.6 ? Kind.TERRACE : v < 0.85 ? Kind.SUNKEN : Kind.FOUNTAIN;
    }

    /** Origin (min x/z of the hall's box, including its outer wall bands) or null. */
    private static int[] hall(int x, int z) {
        int mx = Math.floorDiv(Math.floorDiv(x, CELL), MACRO), mz = Math.floorDiv(Math.floorDiv(z, CELL), MACRO);
        if (r(mx, mz, 50) >= 0.5) return null;
        int x0 = (mx * MACRO + 1) * CELL, z0 = (mz * MACRO + 1) * CELL;
        if (x < x0 || x > x0 + 3 * CELL + BAND - 1 || z < z0 || z > z0 + 3 * CELL + BAND - 1) return null;
        return new int[]{x0, z0};
    }

    /** Origin of the nearest Grand Natatorium to the world origin (for previews/tests). */
    public static int[] firstHall() {
        for (int m = 0; m < 50; m++) {
            for (int mx = -m; mx <= m; mx++) {
                for (int mz = -m; mz <= m; mz++) {
                    if (r(mx, mz, 50) < 0.5) return new int[]{(mx * MACRO + 1) * CELL, (mz * MACRO + 1) * CELL};
                }
            }
        }
        return new int[]{0, 0};
    }

    /** Wall band tunnel: is there an arched tunnel through this wall segment? */
    private static boolean tunnel(int cx, int cz, boolean alongZ) {
        return r(cx, cz, alongZ ? 2 : 3) < 0.8;
    }

    /** Height of the vaulted tunnel's air above the floor at offset d from its centre (-2..2), or 0. */
    private static int vault(int d) {
        if (Math.abs(d) > 2) return 0;
        return 4 + (int) (Math.sqrt(2.6 * 2.6 - d * d) * 1.3);
    }

    public static boolean isDryFloor(int x, int z) {
        if (hall(x, z) != null) return false;
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        if (lx < BAND || lz < BAND) return false;
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        int i = lx - BAND, k = lz - BAND;
        return switch (kind(cx, cz)) {
            case SUNKEN -> !sunkenPool(cx, cz, i, k);
            case FOUNTAIN -> dist(i, k, 6, 6) > 5.2;
            default -> false;
        };
    }

    private static double dist(double a, double b, double ca, double cb) {
        return Math.sqrt((a - ca) * (a - ca) + (b - cb) * (b - cb));
    }

    private static boolean sunkenPool(int cx, int cz, int i, int k) {
        int x0 = 2 + (int) (r(cx, cz, 9) * 3), z0 = 2 + (int) (r(cx, cz, 10) * 3);
        int w = 4 + (int) (r(cx, cz, 11) * 4), d = 4 + (int) (r(cx, cz, 12) * 4);
        return i >= x0 && i < x0 + w && k >= z0 && k < z0 + d;
    }

    // --- blocks ---------------------------------------------------------------------------------

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        int[] hall = hall(x, z);
        if (hall != null) return hallState(x - hall[0], y, z - hall[1], x, z);
        if (y == 0 || y == ROOF_Y) return Blocks.BEDROCK.getDefaultState();
        if (y > ROOF_Y) return AIR;

        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (lx < BAND || lz < BAND) return wallState(x, y, z, lx, lz, cx, cz);
        return roomState(kind(cx, cz), cx, cz, lx - BAND, y, lz - BAND);
    }

    /** Thick tile wall bands with arched, vaulted tunnels through their middles. */
    private static BlockState wallState(int x, int y, int z, int lx, int lz, int cx, int cz) {
        if (lx < BAND && lz < BAND) return y <= CEILING_Y + 1 ? TILE : AIR; // corner block
        boolean alongZ = lx < BAND;            // wall runs along z (separates cells in x)
        int along = alongZ ? lz : lx;          // position along the wall
        int across = alongZ ? lx : lz;         // depth through the wall (0..2)
        int d = along - 9;
        if (tunnel(cx, cz, alongZ) && Math.abs(d) <= 2) {
            int top = FLOOR_Y + vault(d);
            if (y <= FLOOR_Y) return TILE;
            if (y <= top) return AIR;
            if (y == top + 1 && d == 0 && across == 1) return LIGHT; // lamp in the vault's crown
            return TILE;
        }
        if ((y == FLOOR_Y + 1 || y == FLOOR_Y + 2) && across == BAND - 1 && isExitDoor(cx, cz, alongZ, along)) {
            return exitDoor(x, z).getDefaultState()
                    .with(ExitDoorBlock.HALF, y == FLOOR_Y + 1 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
        }
        return y <= CEILING_Y + 1 ? TILE : AIR;
    }

    private static boolean isExitDoor(int cx, int cz, boolean alongZ, int along) {
        if (r(cx, cz, alongZ ? 13 : 14) >= 0.12) return false;
        return along == 4 || along == 14;
    }

    private static BlockState roomState(Kind kind, int cx, int cz, int i, int y, int k) {
        // Ceiling: round skylights, or a coffered grid for terraces, or one big oculus for fountains.
        if (y == CEILING_Y + 1) { // light wells above the coffered ceiling
            return kind == Kind.TERRACE && (i % 4 == 1 || i % 4 == 2) && (k % 4 == 1 || k % 4 == 2) ? LIGHT : TILE;
        }
        if (y == CEILING_Y) {
            return switch (kind) {
                case TERRACE -> (i % 4 == 1 || i % 4 == 2) && (k % 4 == 1 || k % 4 == 2) ? AIR : TILE;
                case FOUNTAIN -> dist(i, k, 6, 6) < 2.6 ? LIGHT : TILE;
                default -> (dist(i, k, 3, 3) < 1.6 || dist(i, k, 3, 9) < 1.6 || dist(i, k, 9, 3) < 1.6 || dist(i, k, 9, 9) < 1.6)
                        ? LIGHT : TILE;
            };
        }
        if (y > CEILING_Y) return AIR;

        return switch (kind) {
            case PILLAR_POOL -> pillarPool(cx, cz, i, y, k);
            case TERRACE -> terrace(cx, cz, i, y, k);
            case SUNKEN -> {
                if (y == 1 && sunkenPool(cx, cz, i, k) && (i + k) % 3 == 0) yield LIGHT;
                if (y <= FLOOR_Y) yield sunkenPool(cx, cz, i, k) && y >= 2 ? WATER : TILE;
                yield AIR;
            }
            case FOUNTAIN -> fountain(i, y, k);
        };
    }

    /** Water wall to wall, a narrow walkway round the edge, round columns rising out of it. */
    private static BlockState pillarPool(int cx, int cz, int i, int y, int k) {
        for (int p = 0; p < 6; p++) {
            double pi = 2 + r(cx, cz, 20 + p) * 9, pk = 2 + r(cx, cz, 40 + p) * 9;
            if (dist(i, k, pi, pk) <= 1.25) {
                int height = p == 0 ? CEILING_Y - FLOOR_Y : 1 + (int) (r(cx, cz, 60 + p) * 3);
                return y <= FLOOR_Y + height ? TILE : AIR;
            }
        }
        boolean edge = i == 0 || i == 12 || k == 0 || k == 12;
        if (y == 1 && !edge && i % 3 == 1 && k % 3 == 1) return LIGHT; // glowing pool floor
        if (y <= 1) return TILE;
        if (y <= FLOOR_Y) return edge ? TILE : WATER;
        return AIR;
    }

    /** Shallow water, a raised ledge across the back reached by a flight of stairs, little tile blocks. */
    private static BlockState terrace(int cx, int cz, int i, int y, int k) {
        int ledgeTop = FLOOR_Y + 3; // walkable at y=8
        if (k >= 8) return y <= ledgeTop ? TILE : AIR;
        if (i >= 5 && i <= 7 && k >= 5) { // stairs up to the ledge, rising toward +z
            int step = FLOOR_Y + (k - 4);
            if (y < step) return TILE;
            if (y == step) return Blocks.QUARTZ_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH);
            return AIR;
        }
        if (y <= FLOOR_Y - 1) return TILE;
        if (y == FLOOR_Y) {
            boolean block = r(cx * 31 + i, cz * 31 + k, 70) < 0.06;
            return block ? TILE : WATER;
        }
        if (y == FLOOR_Y + 1 && r(cx * 31 + i, cz * 31 + k, 70) < 0.06) return TILE; // stepping blocks poke out
        return AIR;
    }

    /** Dry room with a round fountain basin and a column spilling water. */
    private static BlockState fountain(int i, int y, int k) {
        double d = dist(i, k, 6, 6);
        if (d < 1.1) {
            if (y <= FLOOR_Y + 5) return TILE;
            if (y == FLOOR_Y + 6) return WATER;
            return AIR;
        }
        if (d < 4.2) {
            if (y <= FLOOR_Y - 2) return TILE;
            if (y <= FLOOR_Y) return WATER;
            return AIR;
        }
        if (d < 5.2) return y <= FLOOR_Y + 1 ? TILE : AIR; // basin rim
        return y <= FLOOR_Y ? TILE : AIR;
    }

    // --- Grand Natatorium -----------------------------------------------------------------------

    /**
     * hx/hz are relative to the hall box (0..50); the outer 3 on each side are the regular wall
     * bands (with their tunnels), handled by wallState below ceiling height and solid above it.
     */
    private static BlockState hallState(int hx, int y, int hz, int x, int z) {
        int size = 3 * CELL + BAND; // 51
        if (y == HALL_ROOF) return Blocks.BEDROCK.getDefaultState();
        if (y > HALL_ROOF) return AIR;
        int ci = hx - BAND - 22, ck = hz - BAND - 22;
        boolean drain = ci * ci + ck * ck <= 2; // the deep end's drain: it goes somewhere
        if (y == 0) return drain ? AIR : Blocks.BEDROCK.getDefaultState();
        if (drain && y == 1) return WATER; // the floor gives way here
        boolean outer = hx < BAND || hz < BAND || hx >= size - BAND || hz >= size - BAND;
        if (outer) {
            if (y <= CEILING_Y + 1) {
                int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
                return wallState(x, y, z, lx, lz, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
            }
            // Inner face of the hall walls: a grid of lights all the way up.
            boolean innerFace = hx == BAND - 1 || hz == BAND - 1 || hx == size - BAND || hz == size - BAND;
            int along = (hx == BAND - 1 || hx == size - BAND) ? hz : hx;
            if (innerFace && y % 3 == 0 && along % 3 == 0) return LIGHT;
            return TILE;
        }
        int i = hx - BAND, k = hz - BAND; // 0..44
        if (y == HALL_CEILING) return (i % 6 == 2 || k % 6 == 2) ? LIGHT : TILE;

        // Balcony tiers along the north wall (k 0..2) at three heights, lit along the lip.
        for (int tier : new int[]{10, 16, 22}) {
            if (k <= 2 && y == tier) return k == 2 && i % 4 == 0 ? LIGHT : TILE;
            if (k == 3 && y == tier + 1) return Blocks.GLASS_PANE.getDefaultState();
        }

        // Water slide tower (south-west deck corner) with a ladder, and the slide itself.
        if (i >= 1 && i <= 5 && k >= 38 && k <= 42) return y <= 18 ? TILE : AIR;
        if (i == 6 && k == 40 && y >= 5 && y <= 18) return Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.EAST);
        BlockState slide = slide(i, y, k);
        if (slide != null) return slide;

        // Playground (north-east deck): colourful frame, platform, roof, little slide.
        BlockState play = playground(i, y, k);
        if (play != null) return play;

        boolean pool = i >= 8 && i <= 36 && k >= 8 && k <= 36;
        if (pool) {
            if (y == 1 && i % 4 == 2 && k % 4 == 2) return LIGHT; // the natatorium's floor lights
            if (y <= 1) return TILE;
            if (y <= FLOOR_Y) return WATER;
            if (y == FLOOR_Y + 1) { // beach balls floating on the surface
                for (int b = 0; b < 6; b++) {
                    int bi = 10 + (int) (r(x / 64, z / 64, 80 + b) * 25), bk = 10 + (int) (r(x / 64, z / 64, 90 + b) * 25);
                    if (i == bi && k == bk) {
                        return new BlockState[]{Blocks.RED_CONCRETE.getDefaultState(), Blocks.BLUE_CONCRETE.getDefaultState(),
                                Blocks.YELLOW_CONCRETE.getDefaultState()}[b % 3];
                    }
                }
            }
            return AIR;
        }
        return y <= FLOOR_Y ? TILE : AIR;
    }

    private static BlockState slide(int i, int y, int k) {
        int s = i - 6; // step along +x
        if (s < 0 || s > 14) return null;
        int deckY = 18 - s;
        if (deckY < FLOOR_Y + 1) return null;
        if (k >= 39 && k <= 40 && y == deckY) {
            return ((s / 2) % 2 == 0 ? Blocks.ORANGE_CONCRETE : Blocks.YELLOW_CONCRETE).getDefaultState();
        }
        if ((k == 38 || k == 41) && y == deckY + 1) return Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState();
        return null;
    }

    private static BlockState playground(int i, int y, int k) {
        if (i < 38 || i > 43 || k < 1 || k > 6) {
            // little green slide coming off the platform toward +z
            if (i >= 40 && i <= 41 && k >= 7 && k <= 9) {
                int sy = FLOOR_Y + 4 - (k - 6);
                if (y == sy) return Blocks.LIME_CONCRETE.getDefaultState();
            }
            return null;
        }
        boolean post = (i == 38 || i == 43) && (k == 1 || k == 6);
        if (post && y > FLOOR_Y && y <= FLOOR_Y + 7) {
            return new BlockState[]{Blocks.RED_CONCRETE.getDefaultState(), Blocks.BLUE_CONCRETE.getDefaultState(),
                    Blocks.YELLOW_CONCRETE.getDefaultState(), Blocks.GREEN_CONCRETE.getDefaultState()}[(i + k) % 4];
        }
        if (y == FLOOR_Y + 4) return Blocks.LIGHT_BLUE_CONCRETE.getDefaultState();   // platform
        if (y == FLOOR_Y + 8) return Blocks.RED_CONCRETE.getDefaultState();           // roof
        if (y == FLOOR_Y + 5 && (i == 38 || i == 43 || k == 1)) return Blocks.YELLOW_STAINED_GLASS.getDefaultState();
        return y <= FLOOR_Y ? TILE : AIR;
    }

    @Override
    protected String debugText(BlockPos pos) {
        return hall(pos.getX(), pos.getZ()) != null ? "Backrooms: The Poolrooms — Grand Natatorium"
                : "Backrooms: The Poolrooms — " + kind(Math.floorDiv(pos.getX(), CELL), Math.floorDiv(pos.getZ(), CELL));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
