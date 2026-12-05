package com.backroomsmod.world;

import com.backroomsmod.block.StorageBlock;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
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
import java.util.function.Function;

/**
 * Shared base for every Backrooms level: the level describes each block with {@link #stateAt},
 * then gets a chance to add block entities / decorations in {@link #decorate}.
 */
public abstract class BackroomsChunkGenerator extends ChunkGenerator {
    protected final RegistryEntry<Biome> biome;

    protected BackroomsChunkGenerator(RegistryEntry<Biome> biome) {
        super(new FixedBiomeSource(biome));
        this.biome = biome;
    }

    protected static <T extends BackroomsChunkGenerator> MapCodec<T> codecFor(Function<RegistryEntry<Biome>, T> factory) {
        return RecordCodecBuilder.mapCodec(i -> i.group(
                Biome.REGISTRY_CODEC.fieldOf("biome").forGetter((T g) -> g.biome)
        ).apply(i, factory));
    }

    /** World height; must match the dimension_type JSON (min_y is always 0). */
    protected abstract int worldHeight();

    /** The block at a world position (y in [0, worldHeight)). */
    protected abstract BlockState stateAt(int x, int y, int z);

    /** Place block entities / furniture. Only touch blocks inside this chunk. */
    protected void decorate(StructureWorldAccess world, int startX, int startZ, Random random) {}

    protected abstract String debugText(BlockPos pos);

    @Override
    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noiseConfig,
                                                  StructureAccessor structureAccessor, Chunk chunk) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        Heightmap oceanFloor = chunk.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
        int startX = chunk.getPos().getStartX();
        int startZ = chunk.getPos().getStartZ();
        int height = worldHeight();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                for (int y = 0; y < height; y++) {
                    BlockState state = stateAt(startX + dx, y, startZ + dz);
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
        decorate(world, chunk.getPos().getStartX(), chunk.getPos().getStartZ(), world.getRandom());
    }

    /** Exit door block for a position; roughly 1 in 10 is a Door Mimic. */
    protected static net.minecraft.block.Block exitDoor(int x, int z) {
        return LayoutHash.rand(0x4D494D4943L, x, z, 1) < 0.1
                ? com.backroomsmod.block.ModBlocks.MIMIC_DOOR : com.backroomsmod.block.ModBlocks.EXIT_DOOR;
    }

    /** Supply crate block; roughly 1 in 8 is a Crate Mimic (which ignores the loot table). */
    protected static net.minecraft.block.Block supplyCrate(Random random) {
        return random.nextFloat() < 0.12f ? com.backroomsmod.block.ModBlocks.MIMIC_CRATE : com.backroomsmod.block.ModBlocks.SUPPLY_CRATE;
    }

    protected static void placeContainer(StructureWorldAccess world, BlockPos pos, Block block, Direction facing,
                                         RegistryKey<LootTable> loot, Random random) {
        world.setBlockState(pos, block.getDefaultState().with(StorageBlock.FACING, facing), 2);
        if (loot != null && world.getBlockEntity(pos) instanceof LootableInventory inv) {
            inv.setLootTable(loot, random.nextLong());
        }
    }

    @Override
    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        return worldHeight();
    }

    @Override
    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        BlockState[] states = new BlockState[worldHeight()];
        for (int y = 0; y < states.length; y++) states[y] = stateAt(x, y, z);
        return new VerticalBlockSample(0, states);
    }

    @Override
    public void getDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {
        text.add(debugText(pos));
    }

    @Override public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess,
                                StructureAccessor structureAccessor, Chunk chunk, GenerationStep.Carver carverStep) {}
    @Override public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {}
    @Override public void populateEntities(ChunkRegion region) {}
    @Override public int getWorldHeight() { return worldHeight(); }
    @Override public int getSeaLevel() { return 0; }
    @Override public int getMinimumY() { return 0; }
}
