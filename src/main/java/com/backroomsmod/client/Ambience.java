package com.backroomsmod.client;

import com.backroomsmod.world.BackroomsLevel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.random.Random;

/** Per-level ambient particles: petals and light at THE THRESHOLD, dust in the mall, drips in the Poolrooms. */
public final class Ambience {
    public static void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        ClientWorld world = client.world;
        if (p == null || world == null || client.isPaused()) return;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (level == null) return;
        Random r = world.random;
        switch (level) {
            case END -> {
                for (int i = 0; i < 5; i++) { // cherry petals drifting on the sunset wind
                    world.addParticle(ParticleTypes.CHERRY_LEAVES, p.getX() + r.nextGaussian() * 14, p.getY() + 4 + r.nextDouble() * 10,
                            p.getZ() + r.nextGaussian() * 14, 0, 0, 0);
                }
                for (int i = 0; i < 3; i++) { // motes of light rising off the water
                    world.addParticle(ParticleTypes.END_ROD, p.getX() + r.nextGaussian() * 20, 21 + r.nextDouble() * 3,
                            p.getZ() + r.nextGaussian() * 20, 0, 0.01 + r.nextDouble() * 0.02, 0);
                }
            }
            case MALL -> {
                if (r.nextInt(2) == 0) {
                    world.addParticle(ParticleTypes.WHITE_ASH, p.getX() + r.nextGaussian() * 8, p.getY() + r.nextDouble() * 5,
                            p.getZ() + r.nextGaussian() * 8, 0, 0, 0);
                }
            }
            case POOLROOMS -> {
                if (r.nextInt(6) == 0) {
                    world.addParticle(ParticleTypes.DRIPPING_WATER, p.getX() + r.nextGaussian() * 6, 12.9,
                            p.getZ() + r.nextGaussian() * 6, 0, 0, 0);
                }
            }
            case LEVEL2 -> {
                if (r.nextInt(3) == 0) {
                    world.addParticle(ParticleTypes.SMOKE, p.getX() + r.nextGaussian() * 6, 4.5, p.getZ() + r.nextGaussian() * 6, 0, 0.01, 0);
                }
            }
            case GREENHOUSE -> {
                if (r.nextInt(2) == 0) world.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, p.getX() + r.nextGaussian() * 8,
                        p.getY() + r.nextDouble() * 6, p.getZ() + r.nextGaussian() * 8, 0, 0, 0);
            }
            case SUBWAY -> {
                if (r.nextInt(5) == 0) world.addParticle(ParticleTypes.DRIPPING_WATER, p.getX() + r.nextGaussian() * 6, p.getY() + 7,
                        p.getZ() + r.nextGaussian() * 6, 0, 0, 0);
            }
            default -> {}
        }
    }

    private Ambience() {}
}
