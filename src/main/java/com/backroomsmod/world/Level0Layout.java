package com.backroomsmod.world;

/**
 * Pure, deterministic description of Level 0's layout. Every block position can be asked
 * "is this a wall?" without knowing about neighbouring chunks, so chunks always line up.
 *
 * The world is a grid of 8x8 cells. Walls sit on the grid lines; each wall segment is present
 * or not at random and usually has a 2-wide doorway. Cells are grouped into regions that change
 * the feel: normal rooms, open pillar halls, dense corridors, and dark zones with dead lights.
 */
public final class Level0Layout {
    public static final int FLOOR_Y = 1;   // carpet layer
    public static final int CEILING_Y = 6; // ceiling tiles / lights
    public static final int CELL = 8;
    private static final int REGION_CELLS = 6;
    private static final long SEED = 0x6261636B726F6F6DL;

    public enum Region { NORMAL, OPEN_HALL, DENSE, DARK }
    public enum Light { NONE, LIT, BROKEN }
    public enum CellFeature { NONE, OFFICE, LONE_CHAIR }

    /** Rare cell contents: abandoned offices (walled in, with doors) and lone chairs. */
    public static CellFeature cellFeature(int cx, int cz) {
        if (region(cx, cz) == Region.OPEN_HALL) return CellFeature.NONE;
        double v = rand(cx, cz, 12);
        if (v < 0.015) return CellFeature.OFFICE;
        if (v < 0.035) return CellFeature.LONE_CHAIR;
        return CellFeature.NONE;
    }

    public static boolean isOffice(int cx, int cz) {
        return cellFeature(cx, cz) == CellFeature.OFFICE;
    }

    /** True if this floor block is inside an office cell (gets office carpet). */
    public static boolean isOfficeFloor(int x, int z) {
        return Math.floorMod(x, CELL) != 0 && Math.floorMod(z, CELL) != 0
                && isOffice(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
    }

    /** Offices always have all four walls, each with a doorway. */
    private static boolean bordersOffice(int i, int j, boolean alongZ) {
        return alongZ ? isOffice(i - 1, j) || isOffice(i, j) : isOffice(i, j - 1) || isOffice(i, j);
    }

    public static Region region(int cx, int cz) {
        double r = rand(Math.floorDiv(cx, REGION_CELLS), Math.floorDiv(cz, REGION_CELLS), 1);
        if (r < 0.68) return Region.NORMAL;
        if (r < 0.73) return Region.OPEN_HALL;   // rare now: Level 0 should feel closed in
        if (r < 0.88) return Region.DENSE;
        return Region.DARK;
    }

    /** Wall segment starting at grid point (i, j). alongZ = runs from (i,j) towards (i,j+1). */
    private static boolean segment(int i, int j, boolean alongZ) {
        if (bordersOffice(i, j, alongZ)) return true;
        double p = switch (region(i, j)) {
            case OPEN_HALL -> 0.0;
            case DENSE -> 0.8;
            default -> 0.5;
        };
        return rand(i, j, alongZ ? 2 : 3) < p;
    }

    /** Doorway offset inside a segment (1..5, spans offset and offset+1), or -1 for a solid wall. */
    private static int door(int i, int j, boolean alongZ) {
        if (!bordersOffice(i, j, alongZ) && rand(i, j, alongZ ? 4 : 5) < 0.25) return -1;
        return 1 + (int) (rand(i, j, alongZ ? 6 : 7) * 5);
    }

    public static boolean isWall(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        if (lx == 0 && lz == 0) {
            if (segment(cx, cz, true) || segment(cx, cz - 1, true)
                    || segment(cx, cz, false) || segment(cx - 1, cz, false)) return true;
            return region(cx, cz) == Region.OPEN_HALL && rand(cx, cz, 8) < 0.55; // lone pillar
        }
        if (lx == 0) {
            if (!segment(cx, cz, true)) return false;
            int d = door(cx, cz, true);
            return !(d >= 0 && (lz == d || lz == d + 1));
        }
        if (lz == 0) {
            if (!segment(cx, cz, false)) return false;
            int d = door(cx, cz, false);
            return !(d >= 0 && (lx == d || lx == d + 1));
        }
        return false;
    }

    public static boolean isOpen(int x, int z) {
        return landmark(x, z) == null && !isWall(x, z);
    }

    // --- landmarks: big set-piece rooms (Atrium, Flooded Room, Cubicle Farm) -------------------
    public static final int ATRIUM = 0, FLOODED = 1, CUBICLES = 2;
    public static final int LANDMARK_SIZE = 24; // box is 25x25 including its walls
    private static final int LANDMARK_MACRO = 8; // one chance per 8x8 cells

    /** {kind, x0, z0} if this position is inside a landmark box, else null. */
    public static int[] landmark(int x, int z) {
        int mx = Math.floorDiv(Math.floorDiv(x, CELL), LANDMARK_MACRO);
        int mz = Math.floorDiv(Math.floorDiv(z, CELL), LANDMARK_MACRO);
        if (rand(mx, mz, 20) >= 0.45) return null;
        int x0 = (mx * LANDMARK_MACRO + 2) * CELL, z0 = (mz * LANDMARK_MACRO + 2) * CELL;
        if (x < x0 || x > x0 + LANDMARK_SIZE || z < z0 || z > z0 + LANDMARK_SIZE) return null;
        return new int[]{(int) (rand(mx, mz, 21) * 3), x0, z0};
    }

    public static boolean isStained(int x, int z) {
        return rand(x, z, 11) < 0.12;
    }

    /** Fluorescent panels: 2 blocks long, one per cell, in the cell's middle. */
    public static Light light(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        if (lz != 4 || (lx != 3 && lx != 4)) return Light.NONE;
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        double r = rand(cx, cz, 9);
        if (region(cx, cz) == Region.DARK) {
            return r < 0.12 ? Light.LIT : r < 0.35 ? Light.BROKEN : Light.NONE;
        }
        return r < 0.06 ? Light.NONE : r < 0.13 ? Light.BROKEN : Light.LIT;
    }

    /** Exit doors set into solid wall segments (2 blocks tall at y=2..3). */
    public static boolean isExitDoor(int x, int z) {
        int lx = Math.floorMod(x, CELL), lz = Math.floorMod(z, CELL);
        if ((lx == 0) == (lz == 0)) return false; // grid point or open floor
        if (!isWall(x, z)) return false;
        int cx = Math.floorDiv(x, CELL), cz = Math.floorDiv(z, CELL);
        boolean alongZ = lx == 0;
        if (rand(cx, cz, alongZ ? 13 : 14) >= 0.025) return false;
        int slot = 1 + (int) (rand(cx, cz, alongZ ? 15 : 16) * 6);
        return (alongZ ? lz : lx) == slot;
    }

    /** Rare supply crate in a cell corner. */
    public static boolean isSupply(int x, int z) {
        if (Math.floorMod(x, CELL) != 2 || Math.floorMod(z, CELL) != 2) return false;
        if (cellFeature(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)) != CellFeature.NONE) return false;
        return rand(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL), 10) < 0.045;
    }

    // --- hashing -----------------------------------------------------------------------------

    private static double rand(int a, int b, int salt) {
        return (hash(a, b, salt) >>> 11) * 0x1.0p-53;
    }

    private static long hash(int a, int b, int salt) {
        long h = SEED ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private Level0Layout() {}
}
