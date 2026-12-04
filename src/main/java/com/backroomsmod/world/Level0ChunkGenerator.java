package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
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
                return ModBlocks.EXIT_DOOR.getDefaultState()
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

    @Override
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {
        // A 16x16 chunk holds exactly 2x2 cells, so everything below stays inside this chunk.
        for (int cx = startX / Level0Layout.CELL; cx < (startX + 16) / Level0Layout.CELL; cx++) {
            for (int cz = startZ / Level0Layout.CELL; cz < (startZ + 16) / Level0Layout.CELL; cz++) {
                int ox = cx * Level0Layout.CELL, oz = cz * Level0Layout.CELL;
                switch (Level0Layout.cellFeature(cx, cz)) {
                    case OFFICE -> placeOffice(world, ox, oz, random);
                    case LONE_CHAIR -> place(world, ox + 3 + random.nextInt(3), oz + 2 + random.nextInt(5),
                            ModBlocks.OFFICE_CHAIR.getDefaultState()
                                    .with(FurnitureBlock.FACING, Direction.Type.HORIZONTAL.random(random)));
                    case NONE -> {
                        if (Level0Layout.isSupply(ox + 2, oz + 2)) {
                            placeContainer(world, new BlockPos(ox + 2, Level0Layout.FLOOR_Y + 1, oz + 2),
                                    ModBlocks.SUPPLY_CRATE, Direction.Type.HORIZONTAL.random(random), SUPPLY_LOOT, random);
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
