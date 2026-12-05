package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Blue Hour: an endless school, forever at dusk. Wide locker-lined halls, classrooms with rows
 * of desks and chalkboards, and open-air courtyards between the wings where you can see the
 * deep blue sky through the windows. The sun never quite sets.
 *
 * Along z every 32 blocks: hall (lz 28..31 + 0..3, 8 wide), classrooms A (lz 4..13, door wall
 * at lz 4, windows at lz 13), courtyard (lz 14..17, open sky), classrooms B (lz 18..27, windows
 * at lz 18, door wall at lz 27). Classrooms are 12 wide. Cross halls every 72 blocks in x.
 */
public class SchoolChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<SchoolChunkGenerator> CODEC = codecFor(SchoolChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    private static final int CEILING_Y = 6;
    private static final long SEED = 0x5343484FL;

    public SchoolChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isHall(int lz) { return lz >= 28 || lz <= 3; }
    private static boolean isCourt(int lz) { return lz >= 14 && lz <= 17; }
    private static boolean isCross(int x) { return Math.floorMod(x, 72) <= 3; }

    public static boolean isWalkable(int x, int z) {
        int lz = Math.floorMod(z, 32);
        return (isHall(lz) || isCross(x)) && !isCourt(lz);
    }

    @Override
    protected int worldHeight() {
        return 32;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        BlockState air = Blocks.AIR.getDefaultState();
        if (y == 0) return Blocks.BEDROCK.getDefaultState();
        int lz = Math.floorMod(z, 32), lx = Math.floorMod(x, 12);
        boolean cross = isCross(x);

        if (isCourt(lz)) { // open-air courtyard: grass, flowers, the odd bench, sky above
            if (y == FLOOR_Y) return cross ? Blocks.STONE_BRICKS.getDefaultState() : Blocks.GRASS_BLOCK.getDefaultState();
            if (y == FLOOR_Y + 1 && !cross) {
                double v = r(x, z, 1);
                if (v < 0.25) return Blocks.SHORT_GRASS.getDefaultState();
                if (v < 0.30) return Blocks.CORNFLOWER.getDefaultState();
                if (v < 0.33) return Blocks.AZURE_BLUET.getDefaultState();
                if (lz == 15 && Math.floorMod(x, 20) < 2 && Math.floorMod(x, 40) < 20) {
                    return Blocks.OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH);
                }
            }
            return air;
        }
        if (y > CEILING_Y + 1) return air;
        if (y == CEILING_Y + 1) return Blocks.STONE_BRICKS.getDefaultState(); // roof
        if (isHall(lz) || cross) return hallState(x, y, lz, lx);
        return classroomState(x, y, z, lz, lx);
    }

    private static BlockState hallState(int x, int y, int lz, int lx) {
        if (y == FLOOR_Y) return ((x + lz) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_BLUE_TERRACOTTA).getDefaultState();
        if (y == CEILING_Y) {
            if ((lz == 31 || lz == 0) && Math.floorMod(x, 4) == 1) {
                return r(x, lz, 2) < 0.15 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState().with(FluorescentLightBlock.LIT, false)
                        .with(FluorescentLightBlock.BROKEN, true) : ModBlocks.FLUORESCENT_LIGHT.getDefaultState();
            }
            return ModBlocks.CEILING_TILE.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    private static BlockState classroomState(int x, int y, int z, int lz, int lx) {
        boolean sideA = lz <= 13;
        boolean doorWall = sideA ? lz == 4 : lz == 27;
        boolean windowWall = sideA ? lz == 13 : lz == 18;
        int room = Math.floorDiv(x, 12), row = Math.floorDiv(z, 32) * 2 + (sideA ? 0 : 1);
        if (y == FLOOR_Y) return Blocks.LIGHT_GRAY_TERRACOTTA.getDefaultState();
        if (y == CEILING_Y) {
            boolean lightSpot = lx == 6 && (lz == 7 || lz == 10 || lz == 21 || lz == 24);
            if (lightSpot) return r(room, row, 3) < 0.4 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                    : ModBlocks.FLUORESCENT_LIGHT.getDefaultState().with(FluorescentLightBlock.LIT, false);
            return ModBlocks.CEILING_TILE.getDefaultState();
        }
        if (doorWall) { // lockers on the hall side, a door into each classroom
            if (lx == 6 && (y == 2 || y == 3)) {
                if (r(room, row, 4) < 0.06) {
                    return exitDoor(x, z).getDefaultState()
                            .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
                }
                return Blocks.BIRCH_DOOR.getDefaultState().with(DoorBlock.FACING, sideA ? Direction.SOUTH : Direction.NORTH)
                        .with(DoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER).with(DoorBlock.HINGE, DoorHinge.LEFT);
            }
            if (y == 2 || y == 3) return ModBlocks.LOCKER.getDefaultState();
            return Blocks.WHITE_TERRACOTTA.getDefaultState();
        }
        if (windowWall) { // brick outside wall with a band of windows onto the courtyard
            if ((y == 3 || y == 4) && lx % 3 != 0) return Blocks.GLASS.getDefaultState();
            return Blocks.BRICKS.getDefaultState();
        }
        if (lx == 0) return Blocks.WHITE_TERRACOTTA.getDefaultState(); // wall between classrooms
        if (lx == 11 && (y == 3 || y == 4) && (sideA ? lz >= 6 && lz <= 11 : lz >= 20 && lz <= 25)) {
            return ModBlocks.CHALKBOARD.getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = startX + dx, z = startZ + dz;
                if (isCross(x)) continue;
                int lz = Math.floorMod(z, 32), lx = Math.floorMod(x, 12);
                boolean sideA = lz >= 5 && lz <= 12, sideB = lz >= 19 && lz <= 26;
                if (!sideA && !sideB) continue;
                int rowLz = sideA ? lz - 5 : lz - 19; // 0..7
                // student desks in rows facing the chalkboard (east), teacher's desk at the front
                if (lx >= 2 && lx <= 8 && lx % 2 == 0 && rowLz % 2 == 1 && random.nextFloat() < 0.85f) {
                    BlockPos pos = new BlockPos(x, FLOOR_Y + 1, z);
                    world.setBlockState(pos, ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.WEST), 2);
                    if (random.nextFloat() < 0.8f) {
                        world.setBlockState(pos.west(), ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING,
                                random.nextFloat() < 0.85f ? Direction.EAST : Direction.Type.HORIZONTAL.random(random)), 2);
                    }
                }
                if (lx == 10 && rowLz == 3) {
                    world.setBlockState(new BlockPos(x, FLOOR_Y + 1, z),
                            ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.EAST), 2);
                }
            }
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Blue Hour (school)";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
