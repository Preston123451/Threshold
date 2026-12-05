package com.backroomsmod.world;

import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * THE THRESHOLD — the last level, and the way out.
 *
 * A shallow turquoise sea over white tile stretches to the horizon under a sunset that never
 * ends. A white causeway runs east, lit by lamp posts, passing under an endless colonnade of
 * giant arches. Tile monoliths rise out of the water and white cubes float in the sky. At the
 * end: a round plaza, a grand staircase, and at the top a glowing Door between two beacon beams.
 * Walk through it.
 */
public class ThresholdChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<ThresholdChunkGenerator> CODEC = codecFor(ThresholdChunkGenerator::new);

    public static final int SURFACE_Y = 21;     // causeway top (walk on y=22)
    private static final int SEA_FLOOR = 17, SEA_TOP = 20;
    public static final int LENGTH = 280;       // causeway from x=-16 to x=LENGTH
    private static final int PLAZA_X = LENGTH + 20;
    private static final int STAIRS_X = LENGTH + 34, TOP_Y = 33, DOOR_X = LENGTH + 52;
    private static final long SEED = 0x5448524553L;

    private static final BlockState TILE = ModBlocks.POOL_TILE.getDefaultState();
    private static final BlockState LIGHT = ModBlocks.POOL_LIGHT.getDefaultState();
    private static final BlockState QUARTZ = Blocks.SMOOTH_QUARTZ.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();

    public ThresholdChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    public static boolean isWalkable(int x, int z) {
        return x >= -12 && x <= LENGTH && Math.abs(z) <= 2;
    }

    @Override
    protected int worldHeight() {
        return 64;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0) return Blocks.BEDROCK.getDefaultState();
        BlockState s;
        if ((s = finale(x, y, z)) != null) return s;
        if ((s = causeway(x, y, z)) != null) return s;
        if ((s = arch(x, y, z)) != null) return s;
        if ((s = monolith(x, y, z)) != null) return s;
        if ((s = floatingCube(x, y, z)) != null) return s;
        if ((s = relic(x, y, z)) != null) return s;
        if ((s = glassPanel(x, y, z)) != null) return s;
        if ((s = lightPillar(x, y, z)) != null) return s;
        if (y == SEA_TOP && isBuoy(x, z)) return Blocks.SEA_LANTERN.getDefaultState(); // glowing buoys on the water
        // the sea: white tile under a shallow, glassy turquoise layer
        if (y < SEA_FLOOR) return TILE;
        if (y == SEA_FLOOR) return Math.floorMod(x, 8) == 0 && Math.floorMod(z, 8) == 0 ? LIGHT : TILE;
        if (y <= SEA_TOP) return Blocks.WATER.getDefaultState();
        return AIR;
    }

    /** The white causeway with lamp posts and a lit centre line. */
    private static BlockState causeway(int x, int y, int z) {
        if (x < -16 || x > PLAZA_X || Math.abs(z) > 3) return null;
        if (x == -16 && y > SURFACE_Y && y <= SURFACE_Y + 6) return TILE; // the wall behind you
        if (y < SEA_FLOOR || y > SURFACE_Y + 4) return null;
        if (y <= SURFACE_Y) {
            if (y == SURFACE_Y && z == 0 && Math.floorMod(x, 6) == 0) return LIGHT;
            return Math.abs(z) == 3 ? QUARTZ : TILE;
        }
        if (Math.abs(z) == 3 && Math.floorMod(x, 12) == 0) { // lamp posts
            if (y <= SURFACE_Y + 3) return QUARTZ;
            return Blocks.END_ROD.getDefaultState();
        }
        return AIR;
    }

    /** A colonnade of giant semicircular arches over the causeway, every 32 blocks. */
    private static BlockState arch(int x, int y, int z) {
        if (x < 0 || x > LENGTH - 16 || Math.abs(Math.floorMod(x, 32) - 16) > 1) return null;
        int az = Math.abs(z);
        if (az > 9) return null;
        if (az >= 7 && y >= SEA_FLOOR && y <= 42) { // the legs
            return y % 6 == 0 && az == 7 ? LIGHT : TILE;
        }
        if (y > 42 && az <= 9) { // semicircular crown, two thick
            double outer = 42 + Math.sqrt(Math.max(0, 81 - az * az));
            double inner = 42 + Math.sqrt(Math.max(0, 49 - az * az));
            if (y <= outer && y > inner - 0.5) return (y + az) % 4 == 0 ? LIGHT : TILE;
        }
        return null;
    }

    /** Lone tile monoliths rising from the sea, some crowned with a light. */
    private static BlockState monolith(int x, int y, int z) {
        int gx = Math.floorDiv(x, 40), gz = Math.floorDiv(z, 40);
        if (r(gx, gz, 1) >= 0.4) return null;
        double cx = gx * 40 + 8 + r(gx, gz, 2) * 24, cz = gz * 40 + 8 + r(gx, gz, 3) * 24;
        if (Math.abs(cz) < 16 && cx > -40 && cx < PLAZA_X + 40) return null; // keep the causeway clear
        int top = 30 + (int) (r(gx, gz, 4) * 28);
        double d = Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
        if (d > 1.6 || y < SEA_FLOOR || y > top) return null;
        return y >= top - 1 ? LIGHT : TILE;
    }

    /** White cubes hanging in the sky, a band of light round their middles. */
    private static BlockState floatingCube(int x, int y, int z) {
        int gx = Math.floorDiv(x, 24), gz = Math.floorDiv(z, 24);
        if (r(gx, gz, 10) >= 0.3) return null;
        int size = 2 + (int) (r(gx, gz, 11) * 5);
        int x0 = gx * 24 + 4 + (int) (r(gx, gz, 12) * 14), z0 = gz * 24 + 4 + (int) (r(gx, gz, 13) * 14);
        int y0 = 28 + (int) (r(gx, gz, 14) * 26);
        if (Math.abs(z0) < 12 + size && x0 > -30 && x0 < PLAZA_X + 40) return null;
        if (x < x0 || x >= x0 + size || z < z0 || z >= z0 + size || y < y0 || y >= Math.min(63, y0 + size)) return null;
        return y == y0 + size / 2 ? LIGHT : QUARTZ;
    }

    private static boolean nearPath(double x, double z) {
        return Math.abs(z) < 16 && x > -40 && x < PLAZA_X + 40;
    }

    private static boolean isBuoy(int x, int z) {
        if (Math.floorMod(x, 16) != 8 || Math.floorMod(z, 16) != 8 || nearPath(x, z)) return false;
        return r(Math.floorDiv(x, 16), Math.floorDiv(z, 16), 30) < 0.12;
    }

    /** Thin panes of tinted glass hanging in the sky, catching the sunset. */
    private static BlockState glassPanel(int x, int y, int z) {
        int gx = Math.floorDiv(x, 32), gz = Math.floorDiv(z, 32);
        if (r(gx, gz, 31) >= 0.15) return null;
        int px = gx * 32 + 8 + (int) (r(gx, gz, 32) * 16), pz = gz * 32 + 8 + (int) (r(gx, gz, 33) * 16);
        int py = 30 + (int) (r(gx, gz, 34) * 22);
        if (nearPath(px, pz)) return null;
        boolean alongX = r(gx, gz, 35) < 0.5;
        int along = alongX ? x - px : z - pz, across = alongX ? z - pz : x - px;
        if (across != 0 || along < 0 || along > 4 || y < py || y > py + 4) return null;
        return new BlockState[]{Blocks.PINK_STAINED_GLASS.getDefaultState(), Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState(),
                Blocks.WHITE_STAINED_GLASS.getDefaultState(), Blocks.ORANGE_STAINED_GLASS.getDefaultState()}[(int) (r(gx, gz, 36) * 4)];
    }

    /** Columns of light rising straight out of the sea. */
    private static BlockState lightPillar(int x, int y, int z) {
        int gx = Math.floorDiv(x, 28), gz = Math.floorDiv(z, 28);
        if (r(gx, gz, 40) >= 0.1) return null;
        int px = gx * 28 + 14, pz = gz * 28 + 14;
        if (x != px || z != pz || nearPath(px, pz) || y <= SEA_TOP || y > SEA_TOP + 9) return null;
        return Blocks.END_ROD.getDefaultState();
    }

    /**
     * Super rare: pieces of the Poolrooms that drifted all the way out here. A lifeguard tower,
     * a lone pool ladder, a broken slide, a tile archway, sun loungers under an umbrella, beach balls.
     */
    private static BlockState relic(int x, int y, int z) {
        int gx = Math.floorDiv(x, 96), gz = Math.floorDiv(z, 96);
        if (r(gx, gz, 50) >= 0.06) return null;
        int cx = gx * 96 + 20 + (int) (r(gx, gz, 51) * 56), cz = gz * 96 + 20 + (int) (r(gx, gz, 52) * 56);
        if (Math.abs(cz) < 26 || (cx > LENGTH - 30 && cx < DOOR_X + 30 && Math.abs(cz) < 40)) return null;
        int dx = x - cx, dz = z - cz;
        if (Math.abs(dx) > 9 || Math.abs(dz) > 9) return null;
        BlockState tile = TILE, white = Blocks.WHITE_CONCRETE.getDefaultState();
        switch ((int) (r(gx, gz, 53) * 6)) {
            case 0 -> { // lifeguard tower on a little tile island
                if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && y >= SEA_FLOOR && y <= SEA_TOP + 1) return tile;
                if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && y > SEA_TOP + 1 && y <= SEA_TOP + 5) return white;
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y == SEA_TOP + 6) return Blocks.BIRCH_PLANKS.getDefaultState();
                if (dx == 0 && dz == 1 && y == SEA_TOP + 7) return Blocks.RED_CONCRETE.getDefaultState();
                if (dx == 0 && dz == 0 && y == SEA_TOP + 7) return Blocks.BIRCH_SLAB.getDefaultState();
            }
            case 1 -> { // a lone pool ladder rising from the open sea
                if (dx == 0 && dz == 0 && y >= SEA_FLOOR && y <= SEA_TOP + 1) return tile;
                if (dx == 0 && dz == 1 && y >= SEA_FLOOR + 1 && y <= SEA_TOP + 1) {
                    return Blocks.LADDER.getDefaultState().with(net.minecraft.block.LadderBlock.FACING, net.minecraft.util.math.Direction.SOUTH);
                }
            }
            case 2 -> { // a broken piece of water slide, still on its pillar
                if (dx == -6 && Math.abs(dz) <= 1 && y >= SEA_FLOOR && y <= SEA_TOP + 10) return tile;
                int s = dx + 5;
                if (s >= 0 && s <= 11 && dz >= 0 && dz <= 1 && y == SEA_TOP + 10 - s) {
                    return ((s / 2) % 2 == 0 ? Blocks.BLUE_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE).getDefaultState();
                }
                if (s >= 0 && s <= 11 && (dz == -1 || dz == 2) && y == SEA_TOP + 11 - s) return Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState();
            }
            case 3 -> { // a Poolrooms archway standing in the water, keystone lit
                if (Math.abs(dz) <= 1 && Math.abs(dx) <= 5 && y >= SEA_FLOOR && y <= SEA_TOP + 10) {
                    int open = Math.abs(dx) <= 2 ? 4 + (int) (Math.sqrt(2.6 * 2.6 - dx * dx) * 1.3) : -1;
                    if (y > SEA_TOP && y <= SEA_TOP + open) return null;
                    if (dx == 0 && y == SEA_TOP + open + 1) return ModBlocks.POOL_LIGHT.getDefaultState();
                    return tile;
                }
            }
            case 4 -> { // sun loungers and an umbrella on a tile island
                if (Math.abs(dx) <= 3 && Math.abs(dz) <= 2 && y >= SEA_FLOOR && y <= SEA_TOP + 1) return tile;
                if ((dx == -2 || dx == 2) && dz >= -1 && dz <= 1 && y == SEA_TOP + 2) {
                    return dz == -1 ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState();
                }
                if (dx == 0 && dz == 0 && y >= SEA_TOP + 2 && y <= SEA_TOP + 5) return Blocks.CHAIN.getDefaultState();
                if (y == SEA_TOP + 6 && dx * dx + dz * dz <= 6) {
                    return ((dx + dz) % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL).getDefaultState();
                }
            }
            default -> { // beach balls bobbing on the water
                if (y == SEA_TOP + 1) {
                    for (int b = 0; b < 5; b++) {
                        int bx = (int) (r(gx, gz, 60 + b) * 13) - 6, bz = (int) (r(gx, gz, 70 + b) * 13) - 6;
                        if (dx == bx && dz == bz) return new BlockState[]{Blocks.RED_CONCRETE.getDefaultState(),
                                Blocks.YELLOW_CONCRETE.getDefaultState(), Blocks.BLUE_CONCRETE.getDefaultState()}[b % 3];
                    }
                }
            }
        }
        return null;
    }

    /** The plaza, the grand staircase, the summit and the Door. */
    private static BlockState finale(int x, int y, int z) {
        if (x < LENGTH || x > DOOR_X + 12 || Math.abs(z) > 24) return null;
        double pd = Math.sqrt((x - PLAZA_X) * (double) (x - PLAZA_X) + z * (double) z);
        // summit platform and the Door
        if (x >= DOOR_X - 6 && x <= DOOR_X + 6 && Math.abs(z) <= 10) {
            if (y < SEA_FLOOR) return TILE;
            if (y <= TOP_Y) return (y == TOP_Y && (Math.abs(z) == 10 || x == DOOR_X + 6)) ? LIGHT : QUARTZ;
            if (x == DOOR_X) {
                int az = Math.abs(z);
                if (az == 4 && y <= TOP_Y + 11) return y % 3 == 0 ? LIGHT : QUARTZ;            // door posts
                if (az <= 4 && (y == TOP_Y + 11 || y == TOP_Y + 12)) return QUARTZ;            // lintel
                if (az <= 3 && y <= TOP_Y + 10) return ModBlocks.THRESHOLD_PORTAL.getDefaultState();
            }
            if (Math.abs(z) == 8 && x == DOOR_X && y == TOP_Y + 1) return Blocks.AIR.getDefaultState(); // beacon spot (decorate)
            return AIR;
        }
        // the grand staircase: 9 wide, climbing from the plaza to the summit
        if (x >= STAIRS_X && x < STAIRS_X + (TOP_Y - SURFACE_Y) && Math.abs(z) <= 4) {
            int step = SURFACE_Y + 1 + (x - STAIRS_X);
            if (y < SEA_FLOOR) return TILE;
            if (y < step) return QUARTZ;
            if (y == step) return Math.abs(z) == 4 ? QUARTZ
                    : Blocks.QUARTZ_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST);
            if (Math.abs(z) == 4 && y == step + 1 && (x - STAIRS_X) % 3 == 0) return Blocks.END_ROD.getDefaultState();
            return AIR;
        }
        // the round plaza
        if (pd <= 22) {
            if (y < SEA_FLOOR || y > SURFACE_Y + 1) return y > SURFACE_Y + 1 ? AIR : TILE;
            if (y == SURFACE_Y) {
                if (Math.abs(pd - 16) < 0.5 || Math.abs(pd - 8) < 0.5) return LIGHT; // lit rings in the floor
                return pd > 21 ? QUARTZ : TILE;
            }
            if (y == SURFACE_Y + 1 && pd > 21 && Math.abs(z) > 4) return Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState();
            return y < SURFACE_Y ? TILE : AIR;
        }
        return null;
    }

    /** Two beacons beside the Door, under coloured glass: pink and sky-blue beams into the sunset. */
    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int side : new int[]{-8, 8}) {
            BlockPos beacon = new BlockPos(DOOR_X, TOP_Y + 1, side);
            if (beacon.getX() < startX || beacon.getX() >= startX + 16 || beacon.getZ() < startZ || beacon.getZ() >= startZ + 16) continue;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos base = beacon.add(dx, -1, dz);
                    if (base.getX() >= startX && base.getX() < startX + 16 && base.getZ() >= startZ && base.getZ() < startZ + 16) {
                        world.setBlockState(base, Blocks.IRON_BLOCK.getDefaultState(), 2);
                    }
                }
            }
            world.setBlockState(beacon, Blocks.BEACON.getDefaultState(), 2);
            world.setBlockState(beacon.up(), (side < 0 ? Blocks.PINK_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS).getDefaultState(), 2);
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "THE THRESHOLD — " + Math.max(0, DOOR_X - pos.getX()) + " blocks to the Door";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
