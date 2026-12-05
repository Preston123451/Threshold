package com.backroomsmod.world;

import com.backroomsmod.block.ExitDoorBlock;
import com.backroomsmod.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Level ! — "Run For Your Life". One long red-lit corridor heading east from x=0. Debris you
 * have to jump or dodge. Something starts chasing you a few seconds after you arrive.
 * The door at the far end is a way out of the Backrooms.
 */
public class RunChunkGenerator extends BackroomsChunkGenerator {
    public static final MapCodec<RunChunkGenerator> CODEC = codecFor(RunChunkGenerator::new);

    public static final int FLOOR_Y = 1;
    public static final int CEILING_Y = 6;
    public static final int LENGTH = 360;
    private static final long SEED = 0x52554E21L;

    public RunChunkGenerator(RegistryEntry<Biome> biome) {
        super(biome);
    }

    private static double r(int a, int salt) {
        return LayoutHash.rand(SEED, a, 0, salt);
    }

    public static boolean inCorridor(int x, int z) {
        return x >= -16 && x <= LENGTH && Math.abs(z) <= 2;
    }

    /** Height of debris at this spot (0 = clear). Full-width rows are 1 high (jump), half-width are 2 (dodge). */
    private static int obstacle(int x, int z) {
        if (x < 12 || x > LENGTH - 6 || Math.floorMod(x, 18) != 0) return 0;
        int i = x / 18;
        if (r(i, 1) >= 0.7) return 0;
        if (r(i, 2) < 0.5) return 1;
        boolean north = r(i, 3) < 0.5;
        return (north ? z <= 0 : z >= 0) ? 2 : 0;
    }

    public static boolean isOpen(int x, int z) {
        return inCorridor(x, z) && obstacle(x, z) == 0;
    }

    @Override
    protected int worldHeight() {
        return 16;
    }

    @Override
    protected BlockState stateAt(int x, int y, int z) {
        if (y == 0 || y == CEILING_Y + 1) return Blocks.BEDROCK.getDefaultState();
        if (y > CEILING_Y + 1) return Blocks.AIR.getDefaultState();
        // Red-lit alcoves behind glass every 24 blocks.
        int seg = Math.floorMod(x, 24);
        if (x > 8 && x < LENGTH - 8 && seg >= 4 && seg <= 8 && Math.abs(z) >= 3 && Math.abs(z) <= 5) {
            int az = Math.abs(z);
            if (y == FLOOR_Y) return ModBlocks.MOIST_CARPET.getDefaultState();
            if (az == 3 && (y == 3 || y == 4)) return Blocks.RED_STAINED_GLASS.getDefaultState();
            if (az == 4 && y >= 2 && y <= 4) return Blocks.AIR.getDefaultState();
            if (az == 5 && y == 3 && seg == 6) return ModBlocks.EMERGENCY_LIGHT.getDefaultState();
        }
        // Archways the corridor squeezes through.
        if (x > 8 && x < LENGTH - 8 && seg == 12 && inCorridor(x, z)) {
            if (Math.abs(z) == 2 && y >= 2 && y <= 5) return ModBlocks.STAINED_WALLPAPER.getDefaultState();
            if (y == 5) return ModBlocks.STAINED_WALLPAPER.getDefaultState();
        }
        if (!inCorridor(x, z)) {
            if (x == LENGTH + 1 && z == 0 && (y == 2 || y == 3)) {
                return ModBlocks.EXIT_DOOR.getDefaultState()
                        .with(ExitDoorBlock.HALF, y == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            return ModBlocks.STAINED_WALLPAPER.getDefaultState();
        }
        if (y == CEILING_Y) {
            return (Math.floorMod(x, 6) == 0 && z == 0 ? ModBlocks.EMERGENCY_LIGHT : ModBlocks.CEILING_TILE).getDefaultState();
        }
        if (y == FLOOR_Y) return ModBlocks.MOIST_CARPET.getDefaultState();
        int obstacle = obstacle(x, z);
        if (obstacle > 0 && y < FLOOR_Y + 1 + obstacle) return ModBlocks.CEILING_TILE.getDefaultState();
        return Blocks.AIR.getDefaultState();
    }

    @Override
    protected String debugText(BlockPos pos) {
        return "Backrooms Level ! — " + Math.max(0, LENGTH - pos.getX()) + " blocks to the door";
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
