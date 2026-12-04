package com.backroomsmod.world;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.StorageBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.noise.NoiseConfig;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Builds Level 0 column by column from {@link Level0Layout}. */
public class Level0ChunkGenerator extends ChunkGenerator {
    public static final MapCodec<Level0ChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.REGISTRY_CODEC.fieldOf("biome").forGetter(g -> g.biome)
    ).apply(i, Level0ChunkGenerator::new));

    public static final RegistryKey<LootTable> SUPPLY_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/level0_supplies"));
    public static final RegistryKey<LootTable> OFFICE_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, BackroomsMod.id("chests/office_cabinet"));

    private static final int MIN_Y = 0;
    private static final int HEIGHT = 16;

    private final RegistryEntry<Biome> biome;

    public Level0ChunkGenerator(RegistryEntry<Biome> biome) {
        super(new FixedBiomeSource(biome));
        this.biome = biome;
    }

    /** The block at a given position, for y in [MIN_Y, MIN_Y + HEIGHT). */
    private static BlockState stateAt(int x, int y, int z) {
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
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noiseConfig,
                                                  StructureAccessor structureAccessor, Chunk chunk) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        Heightmap oceanFloor = chunk.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = startX + dx, z = startZ + dz;
                for (int y = MIN_Y; y <= Level0Layout.CEILING_Y + 1; y++) {
                    BlockState state = stateAt(x, y, z);
                    if (state.isAir()) continue;
                    chunk.setBlockState(pos.set(dx, y, dz), state, false);
                    oceanFloor.trackUpdate(dx, y, dz, state);
                    worldSurface.trackUpdate(dx, y, dz, state);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void generateFeatures(StructureWorldAccess world, Chunk chunk, StructureAccessor structureAccessor) {
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        Random random = world.getRandom();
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
                            placeContainer(world, ox + 2, oz + 2, ModBlocks.SUPPLY_CRATE, Direction.Type.HORIZONTAL.random(random),
                                    SUPPLY_LOOT, random);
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
        placeContainer(world, ox + 7, oz + 1, ModBlocks.FILING_CABINET, Direction.WEST, OFFICE_LOOT, random);
        if (random.nextBoolean()) {
            placeContainer(world, ox + 1, oz + 7, ModBlocks.FILING_CABINET, Direction.EAST, OFFICE_LOOT, random);
        }
    }

    private static void place(StructureWorldAccess world, int x, int z, BlockState state) {
        world.setBlockState(new BlockPos(x, Level0Layout.FLOOR_Y + 1, z), state, 2);
    }

    private static void placeContainer(StructureWorldAccess world, int x, int z, Block block, Direction facing,
                                       RegistryKey<LootTable> loot, Random random) {
        BlockPos pos = new BlockPos(x, Level0Layout.FLOOR_Y + 1, z);
        world.setBlockState(pos, block.getDefaultState().with(StorageBlock.FACING, facing), 2);
        if (world.getBlockEntity(pos) instanceof LootableInventory inv) {
            inv.setLootTable(loot, random.nextLong());
        }
    }

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        return Level0Layout.CEILING_Y + 2;
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        BlockState[] states = new BlockState[HEIGHT];
        for (int y = 0; y < HEIGHT; y++) states[y] = stateAt(x, MIN_Y + y, z);
        return new VerticalBlockSample(MIN_Y, states);
    }

    @Override
    public void getDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {
        text.add("Backrooms Level 0 region: " + Level0Layout.region(
                Math.floorDiv(pos.getX(), Level0Layout.CELL), Math.floorDiv(pos.getZ(), Level0Layout.CELL)));
    }

    @Override protected MapCodec<? extends ChunkGenerator> getCodec() { return CODEC; }
    @Override public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess,
                                StructureAccessor structureAccessor, Chunk chunk, GenerationStep.Carver carverStep) {}
    @Override public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {}
    @Override public void populateEntities(ChunkRegion region) {}
    @Override public int getWorldHeight() { return HEIGHT; }
    @Override public int getSeaLevel() { return MIN_Y; }
    @Override public int getMinimumY() { return MIN_Y; }
}
