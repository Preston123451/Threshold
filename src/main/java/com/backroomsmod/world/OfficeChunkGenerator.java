package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Static Office: an open-plan office floor that never ends. Chest-high cubicle partitions in a
 * 6-block grid, wide aisles every 24 blocks, glass-walled conference rooms, and a CRT monitor
 * on every desk, all showing the same green text. The lights buzz. Some are out.
 */
public class OfficeChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<OfficeChunkGenerator> CODEC = codecFor(OfficeChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    private static final int CEILING_Y = 6;
    private static final long SEED = 0x4F464643L;

    public OfficeChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int b, int salt) {
        return LayoutHash.rand(SEED, a, b, salt);
    }

    private static boolean isAisle(int x, int z) {
        return Math.floorMod(x, 24) <= 2 || Math.floorMod(z, 24) <= 2;
    }

    /** {x0, z0} of a 12x9 glass conference room here, or null. */
    private static int[] conference(int x, int z) {
        int mx = Math.floorDiv(x, 48), mz = Math.floorDiv(z, 48);
        if (r(mx, mz, 1) >= 0.5) return null;
        int x0 = mx * 48 + 6, z0 = mz * 48 + 6;
        if (x < x0 || x > x0 + 11 || z < z0 || z > z0 + 8) return null;
        return new int[]{x0, z0};
    }

    private static boolean isPartition(int x, int z) {
        if (isAisle(x, z)) return false;
        int lx = Math.floorMod(x, 6), lz = Math.floorMod(z, 6);
        if (lz == 0) return lx != 3 && lx != 4;   // opening on the north side of each cubicle
        return lx == 0;
    }

    public static boolean isWalkable(int x, int z) {
        return isAisle(x, z) && conference(x, z) == null && stairwell(x, z) == null;
    }

    /** Concrete stairwell cores (5x5) where the exit doors are. */
    private static int[] stairwell(int x, int z) {
        int mx = Math.floorDiv(x, 72), mz = Math.floorDiv(z, 72);
        if (r(mx, mz, 2) >= 0.6) return null;
        int x0 = mx * 72 + 30, z0 = mz * 72 + 3;
        if (x < x0 || x > x0 + 4 || z < z0 || z > z0 + 4) return null;
        return new int[]{x0, z0, mx, mz};
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        BlockState air = Blocks.AIR.getDefaultState();
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return air;
        if (y == FLOOR_Y) return ModBlocks.OFFICE_CARPET.getDefaultState();
        if (y == CEILING_Y) {
            if (Math.floorMod(x, 6) == 3 && Math.floorMod(z, 6) == 3) {
                double v = r(x, z, 3);
                return v < 0.75 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                        : ModBlocks.FLUORESCENT_LIGHT.getDefaultState().with(FluorescentLightBlock.LIT, false)
                                .with(FluorescentLightBlock.BROKEN, v < 0.9);
            }
            return ModBlocks.CEILING_TILE.getDefaultState();
        }
        int[] well = stairwell(x, z);
        if (well != null) {
            int i = x - well[0], k = z - well[1];
            if (i == 0 || i == 4 || k == 0 || k == 4) {
                if (k == 4 && i == 2 && (y == 2 || y == 3)) {
                    return exitDoor(x, z).getDefaultState()
                            .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
                }
                return ModBlocks.CONCRETE_WALL.getDefaultState();
            }
            return air;
        }
        int[] conf = conference(x, z);
        if (conf != null) {
            int i = x - conf[0], k = z - conf[1];
            boolean wall = i == 0 || i == 11 || k == 0 || k == 8;
            if (wall) {
                if (k == 8 && (i == 5 || i == 6) && y <= 3) return air; // glass door gap
                return y <= 4 ? Blocks.GLASS.getDefaultState() : Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
            }
            return air;
        }
        if (isPartition(x, z) && (y == 2 || y == 3)) {
            return y == 3 && Math.floorMod(x + z, 3) == 0 ? Blocks.GRAY_CONCRETE.getDefaultState() : Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
        }
        return air;
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = startX + dx, z = startZ + dz;
                BlockPos pos = new BlockPos(x, FLOOR_Y + 1, z);
                int[] conf = conference(x, z);
                if (conf != null) { // long table with chairs down both sides
                    int i = x - conf[0], k = z - conf[1];
                    if (i >= 2 && i <= 9 && k == 4) world.setBlockState(pos, ModBlocks.OFFICE_DESK.getDefaultState(), 2);
                    if (i >= 2 && i <= 9 && i % 2 == 0 && (k == 3 || k == 5) && random.nextFloat() < 0.85f) {
                        world.setBlockState(pos, ModBlocks.OFFICE_CHAIR.getDefaultState()
                                .with(FurnitureBlock.FACING, k == 3 ? Direction.SOUTH : Direction.NORTH), 2);
                    }
                    continue;
                }
                if (isAisle(x, z) || stairwell(x, z) != null) continue;
                int lx = Math.floorMod(x, 6), lz = Math.floorMod(z, 6);
                if (lx == 2 && lz == 4) { // desk against the back of each cubicle
                    world.setBlockState(pos, ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.NORTH), 2);
                    world.setBlockState(pos.up(), ModBlocks.CRT_MONITOR.getDefaultState().with(FurnitureBlock.FACING, Direction.NORTH), 2);
                    if (random.nextFloat() < 0.85f) {
                        world.setBlockState(pos.north(), ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING,
                                random.nextFloat() < 0.8f ? Direction.SOUTH : Direction.Type.HORIZONTAL.random(random)), 2);
                    }
                } else if (lx == 5 && lz == 5 && random.nextFloat() < 0.25f) {
                    placeContainer(world, pos, ModBlocks.FILING_CABINET, Direction.WEST, Level0ChunkGenerator.OFFICE_LOOT, random);
                }
            }
        }
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms: Static Office";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
