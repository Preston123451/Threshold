package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/** Level 0: the yellow rooms. Layout comes from {@link Level0Layout}. */
public class Level0ChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<Level0ChunkGenerator> CODEC = codecFor(Level0ChunkGenerator::new);

    public static final RegistryKey<LootTable> SUPPLY_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/level0_supplies"));
    public static final RegistryKey<LootTable> OFFICE_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/office_cabinet"));

    public Level0ChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        int[] lm = Level0Layout.landmark(x, z);
        if (lm != null) return landmarkState(lm[0], x - lm[1], y, z - lm[2]);
        if (y == 0 || y == Level0Layout.CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > Level0Layout.CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        if (y == Level0Layout.CEILING_Y) {
            return switch (Level0Layout.light(x, z)) {
                case LIT -> ModBlocks.FLUORESCENT_LIGHT.getDefaultState();
                case BROKEN -> ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                        .with(FluorescentLightBlock.LIT, false).with(FluorescentLightBlock.BROKEN, true);
                case NONE -> ModBlocks.CEILING_TILE.getDefaultState();
            };
        }
        if (Level0Layout.isWall(x, z)) {
            if ((y == 2 || y == 3) && Level0Layout.isExitDoor(x, z)) {
                return exitDoor(x, z).getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            // Water damage creeps up from the floor.
            boolean stained = y <= Level0Layout.FLOOR_Y + 1 && Level0Layout.isStained(x, z);
            return (stained ? ModBlocks.STAINED_WALLPAPER : ModBlocks.YELLOW_WALLPAPER).getDefaultState();
        }
        if (y == Level0Layout.FLOOR_Y) {
            return (Level0Layout.isOfficeFloor(x, z) ? ModBlocks.OFFICE_CARPET : ModBlocks.MOIST_CARPET).getDefaultState();
        }
        return Blocks.AIR.getDefaultState();
    }

    // --- landmarks ------------------------------------------------------------------------------

    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState SANDSTONE = Blocks.SMOOTH_SANDSTONE.getDefaultState();

    /** i, k in 0..24 across the landmark box (0 and 24 are its walls). */
    private static BlockState landmarkState(int kind, int i, int y, int k) {
        int roof = kind == Level0Layout.ATRIUM ? 14 : Level0Layout.CEILING_Y + 1;
        if (y == 0 || y == roof) return Blocks.BEDROCK.getDefaultState();
        if (y > roof) return AIR;
        int ceiling = roof - 1;
        boolean wall = i == 0 || i == 24 || k == 0 || k == 24;
        if (wall) {
            boolean entrance = (i >= 11 && i <= 13 || k >= 11 && k <= 13) && y >= 2 && y <= 4;
            if (y == 1) return ModBlocks.MOIST_CARPET.getDefaultState();
            if (entrance) return AIR;
            return (kind == Level0Layout.FLOODED && y <= 3 ? ModBlocks.STAINED_WALLPAPER : ModBlocks.YELLOW_WALLPAPER).getDefaultState();
        }
        int ii = i - 1, kk = k - 1; // 0..22
        return switch (kind) {
            case Level0Layout.ATRIUM -> atrium(ii, y, kk, ceiling);
            case Level0Layout.FLOODED -> flooded(ii, y, kk, ceiling);
            default -> cubicles(ii, y, kk, ceiling);
        };
    }

    /** Two storeys: a mezzanine ring at y=7 reached by a flight of stairs, a high lit ceiling, a light cluster. */
    private static BlockState atrium(int ii, int y, int kk, int ceiling) {
        if (y == 1) return ModBlocks.MOIST_CARPET.getDefaultState();
        if (y == ceiling) return ii % 4 == 2 && kk % 4 == 2 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                : ModBlocks.CEILING_TILE.getDefaultState();
        boolean ring = ii <= 3 || ii >= 19 || kk <= 3 || kk >= 19;
        if (ring && y == 7) {
            return ii % 4 == 1 && kk % 4 == 1 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                    : ModBlocks.MOIST_CARPET.getDefaultState();
        }
        boolean railing = ring && (ii == 3 || ii == 19 || kk == 3 || kk == 19)
                && !(ii == 3 && kk >= 9 && kk <= 17) && ii >= 3 && ii <= 19 && kk >= 3 && kk <= 19;
        if (railing && y == 8) return Blocks.SMOOTH_SANDSTONE_SLAB.getDefaultState();
        if (ii >= 4 && ii <= 6 && kk >= 11 && kk <= 16) { // stairs up to the mezzanine, rising northward
            int step = 2 + (16 - kk);
            if (y < step) return SANDSTONE;
            if (y == step) return Blocks.SMOOTH_SANDSTONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH);
            return AIR;
        }
        if (ii >= 10 && ii <= 12 && kk >= 10 && kk <= 12 && y == 11) return ModBlocks.FLUORESCENT_LIGHT.getDefaultState();
        if (ii == 11 && kk == 11 && y == 12) return Blocks.CHAIN.getDefaultState();
        return AIR;
    }

    /** Ankle-deep water held in by a carpet curb, stained walls, mostly dead lights, four pillars. */
    private static BlockState flooded(int ii, int y, int kk, int ceiling) {
        if (y == 1) return ModBlocks.MOIST_CARPET.getDefaultState();
        if (y == ceiling) {
            if (ii % 4 == 2 && kk % 4 == 2) {
                return Level0Layout.isStained(ii * 7, kk * 13)
                        ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                        : ModBlocks.FLUORESCENT_LIGHT.getDefaultState().with(FluorescentLightBlock.LIT, false)
                                .with(FluorescentLightBlock.BROKEN, true);
            }
            return ModBlocks.CEILING_TILE.getDefaultState();
        }
        for (int[] p : new int[][]{{5, 5}, {5, 16}, {16, 5}, {16, 16}}) {
            if (ii >= p[0] && ii <= p[0] + 1 && kk >= p[1] && kk <= p[1] + 1) return ModBlocks.STAINED_WALLPAPER.getDefaultState();
        }
        boolean curb = ii == 0 || ii == 22 || kk == 0 || kk == 22;
        if (y == 2) return curb ? ModBlocks.MOIST_CARPET.getDefaultState() : Blocks.WATER.getDefaultState();
        return AIR;
    }

    /** Grey office carpet and a grid of chest-high cubicle partitions. */
    private static BlockState cubicles(int ii, int y, int kk, int ceiling) {
        if (y == 1) return ModBlocks.OFFICE_CARPET.getDefaultState();
        if (y == ceiling) return ii % 5 == 2 && kk % 5 == 2 ? ModBlocks.FLUORESCENT_LIGHT.getDefaultState()
                : ModBlocks.CEILING_TILE.getDefaultState();
        boolean partition = (ii % 5 == 0 && kk % 5 != 2) || (kk % 5 == 0 && ii % 5 != 2);
        if (partition && (y == 2 || y == 3)) return Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
        return AIR;
    }

    private static void decorateLandmarks(StructureWorldAccess world, int startX, int startZ, Random random) {
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = startX + dx, z = startZ + dz;
                int[] lm = Level0Layout.landmark(x, z);
                if (lm == null) continue;
                int ii = x - lm[1] - 1, kk = z - lm[2] - 1;
                if (ii < 0 || kk < 0 || ii > 22 || kk > 22) continue;
                if (lm[0] == Level0Layout.CUBICLES && ii % 5 == 1 && kk % 5 == 1) {
                    place(world, x, z, ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.SOUTH));
                    if (random.nextFloat() < 0.7f) {
                        world.setBlockState(new BlockPos(x, Level0Layout.FLOOR_Y + 2, z),
                                ModBlocks.CRT_MONITOR.getDefaultState().with(FurnitureBlock.FACING, Direction.SOUTH), 2);
                    }
                    if (random.nextFloat() < 0.8f) {
                        place(world, x, z + 1, ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING,
                                random.nextFloat() < 0.8f ? Direction.NORTH : Direction.Type.HORIZONTAL.random(random)));
                    }
                } else if (lm[0] == Level0Layout.ATRIUM) {
                    double d = Math.sqrt((ii - 11) * (ii - 11) + (kk - 11) * (kk - 11));
                    if (Math.abs(d - 5) < 0.5 && (ii + kk) % 3 == 0) { // a circle of chairs facing the centre
                        Direction facing = Math.abs(ii - 11) > Math.abs(kk - 11)
                                ? (ii > 11 ? Direction.WEST : Direction.EAST) : (kk > 11 ? Direction.NORTH : Direction.SOUTH);
                        place(world, x, z, ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING, facing));
                    }
                }
            }
        }
    }

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        decorateLandmarks(world, startX, startZ, random);
        // A 16x16 chunk holds exactly 2x2 cells, so everything below stays inside this chunk.
        for (int cx = startX / Level0Layout.CELL; cx < (startX + 16) / Level0Layout.CELL; cx++) {
            for (int cz = startZ / Level0Layout.CELL; cz < (startZ + 16) / Level0Layout.CELL; cz++) {
                int ox = cx * Level0Layout.CELL, oz = cz * Level0Layout.CELL;
                if (Level0Layout.landmark(ox + 4, oz + 4) != null) continue;
                switch (Level0Layout.cellFeature(cx, cz)) {
                    case OFFICE -> placeOffice(world, ox, oz, random);
                    case LONE_CHAIR -> place(world, ox + 3 + random.nextInt(3), oz + 2 + random.nextInt(5),
                            ModBlocks.OFFICE_CHAIR.getDefaultState()
                                    .with(FurnitureBlock.FACING, Direction.Type.HORIZONTAL.random(random)));
                    case NONE -> {
                        if (Level0Layout.isSupply(ox + 2, oz + 2)) {
                            placeContainer(world, new BlockPos(ox + 2, Level0Layout.FLOOR_Y + 1, oz + 2),
                                    supplyCrate(random), Direction.Type.HORIZONTAL.random(random), SUPPLY_LOOT, random);
                        }
                    }
                }
            }
        }
    }

    /**
     * Abandoned office: two rows of paired desks with monitors and chairs, filing cabinets in
     * two corners, grey carpet. The outer ring of the cell is kept clear so doorways are never blocked.
     */
    private static void placeOffice(StructureWorldAccess world, int ox, int oz, Random random) {
        for (int row : new int[]{2, 5}) {
            for (int col : new int[]{2, 5}) {
                BlockState desk = ModBlocks.OFFICE_DESK.getDefaultState().with(FurnitureBlock.FACING, Direction.SOUTH);
                place(world, ox + col, oz + row, desk);
                place(world, ox + col + 1, oz + row, desk);
                if (random.nextFloat() < 0.8f) {
                    world.setBlockState(new BlockPos(ox + col + random.nextInt(2), Level0Layout.FLOOR_Y + 2, oz + row),
                            ModBlocks.CRT_MONITOR.getDefaultState().with(FurnitureBlock.FACING, Direction.SOUTH), 2);
                }
                float c = random.nextFloat();
                if (c < 0.7f) {
                    place(world, ox + col + random.nextInt(2), oz + row + 1,
                            ModBlocks.OFFICE_CHAIR.getDefaultState().with(FurnitureBlock.FACING, Direction.NORTH));
                } else if (c < 0.9f) { // pushed back and turned, as if someone left in a hurry
                    place(world, ox + col + random.nextInt(2), oz + row + 1,
                            ModBlocks.OFFICE_CHAIR.getDefaultState()
                                    .with(FurnitureBlock.FACING, Direction.Type.HORIZONTAL.random(random)));
                }
            }
        }
        placeContainer(world, new BlockPos(ox + 7, Level0Layout.FLOOR_Y + 1, oz + 1),
                ModBlocks.FILING_CABINET, Direction.WEST, OFFICE_LOOT, random);
        if (random.nextBoolean()) {
            placeContainer(world, new BlockPos(ox + 1, Level0Layout.FLOOR_Y + 1, oz + 7),
                    ModBlocks.FILING_CABINET, Direction.EAST, OFFICE_LOOT, random);
        }
    }

    private static void place(StructureWorldAccess world, int x, int z, BlockState state) {
        world.setBlockState(new BlockPos(x, Level0Layout.FLOOR_Y + 1, z), state, 2);
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms Level 0 region: " + Level0Layout.region(
                Math.floorDiv(pos.getX(), Level0Layout.CELL), Math.floorDiv(pos.getZ(), Level0Layout.CELL));
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
