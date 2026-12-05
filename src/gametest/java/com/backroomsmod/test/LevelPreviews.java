package com.backroomsmod.test;

import com.backroomsmod.world.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.chunk.ChunkGenerator;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Not a check: renders a floor plan (head-height slice, floor shown where open) and a side
 * cross-section of every level straight from its generator, into build/level-previews/.
 */
public class LevelPreviews implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE, required = false)
    public void renderPreviews(TestContext ctx) throws Exception {
        File dir = new File(System.getProperty("user.dir"), "../level-previews");
        dir.mkdirs();
        var registries = ctx.getWorld().getRegistryManager();
        for (BackroomsLevel level : BackroomsLevel.values()) {
            var biome = registries.get(RegistryKeys.BIOME).getEntry(RegistryKey.of(RegistryKeys.BIOME, level.key.getValue())).orElseThrow();
            ChunkGenerator gen = switch (level) {
                case LEVEL0 -> new Level0ChunkGenerator(biome);
                case LEVEL1 -> new Level1ChunkGenerator(biome);
                case LEVEL2 -> new Level2ChunkGenerator(biome);
                case PARKING -> new ParkingChunkGenerator(biome);
                case HOTEL -> new HotelChunkGenerator(biome);
                case POOLROOMS -> new PoolroomsChunkGenerator(biome);
                case RUN -> new RunChunkGenerator(biome);
                case MALL -> new MallChunkGenerator(biome);
                case SCHOOL -> new SchoolChunkGenerator(biome);
                case END -> new ThresholdChunkGenerator(biome);
                case OFFICE -> new OfficeChunkGenerator(biome);
                case FACILITY -> new FacilityChunkGenerator(biome);
                case DRAINED -> new DrainedChunkGenerator(biome);
                case SUBWAY -> new SubwayChunkGenerator(biome);
                case GREENHOUSE -> new GreenhouseChunkGenerator(biome);
            };
            int size = level == BackroomsLevel.END ? 400 : 200, s = 2;
            int ox0 = 0; int ox = level == BackroomsLevel.END ? -20 : level == BackroomsLevel.RUN ? -10 : 0;
            int oz0 = 0; int oz = level == BackroomsLevel.END || level == BackroomsLevel.RUN ? -size / 2 : 0;
            if (level == BackroomsLevel.POOLROOMS) { // centre on a Grand Natatorium
                int[] h = PoolroomsChunkGenerator.firstHall();
                ox = h[0] - 20;
                oz = h[1] - 20;
            }
            int head = level.spawnY + 1;
            BufferedImage plan = new BufferedImage(size * s, size * s, BufferedImage.TYPE_INT_RGB);
            int height = gen.getWorldHeight();
            BufferedImage section = new BufferedImage(size * s, height * 4, BufferedImage.TYPE_INT_RGB);
            int sectionZ = level == BackroomsLevel.END || level == BackroomsLevel.RUN ? 0
                    : level == BackroomsLevel.POOLROOMS ? oz + 20 + 3 + 40
                    : level.findSpawn(net.minecraft.util.math.random.Random.create(1)).getZ();
            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    var col = gen.getColumnSample(ox + x, oz + z, ctx.getWorld(), null);
                    BlockState at = col.getState(head);
                    int c;
                    if (!at.isAir()) c = color(ctx, at, 1.0);
                    else {
                        int y = head;
                        while (y > 0 && col.getState(y).isAir()) y--;
                        c = color(ctx, col.getState(y), 0.6);
                    }
                    for (int i = 0; i < s; i++) for (int j = 0; j < s; j++) plan.setRGB(x * s + i, z * s + j, c);
                }
                var col = gen.getColumnSample(ox + x, sectionZ, ctx.getWorld(), null);
                for (int y = 0; y < height; y++) {
                    BlockState st = col.getState(y);
                    int c = st.isAir() ? 0x101018 : color(ctx, st, 1.0);
                    for (int i = 0; i < s; i++) for (int j = 0; j < 4; j++) section.setRGB(x * s + i, (height - 1 - y) * 4 + j, c);
                }
            }
            ImageIO.write(plan, "png", new File(dir, level.id + "_plan.png"));
            ImageIO.write(section, "png", new File(dir, level.id + "_section.png"));
        }
        ctx.complete();
    }

    private static int color(TestContext ctx, BlockState state, double shade) {
        int rgb = state.getMapColor(ctx.getWorld(), BlockPos.ORIGIN).color;
        if (state.getLuminance() > 8) rgb = 0xFFF6C8;
        int r = (int) (((rgb >> 16) & 255) * shade), g = (int) (((rgb >> 8) & 255) * shade), b = (int) ((rgb & 255) * shade);
        return (r << 16) | (g << 8) | b;
    }
}
