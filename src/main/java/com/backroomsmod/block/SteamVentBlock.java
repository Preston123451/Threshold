package com.backroomsmod.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Floor grate that blasts scalding steam on a cycle. Don't stand on it while it's venting. */
public class SteamVentBlock extends Block {
    public SteamVentBlock(Settings settings) {
        super(settings);
    }

    public static boolean isVenting(World world, BlockPos pos) {
        return Math.floorMod(world.getTime() + pos.hashCode(), 80) < 30;
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (!world.isClient && entity instanceof LivingEntity living && !living.bypassesSteppingEffects()
                && isVenting(world, pos)) {
            living.damage(world.getDamageSources().hotFloor(), 1.5f);
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!isVenting(world, pos)) return;
        for (int i = 0; i < 4; i++) {
            world.addParticle(ParticleTypes.CLOUD,
                    pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.05, pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                    (random.nextDouble() - 0.5) * 0.02, 0.15 + random.nextDouble() * 0.08, (random.nextDouble() - 0.5) * 0.02);
        }
        if (random.nextInt(4) == 0) {
            world.playSoundAtBlockCenter(pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS,
                    0.25f, 1.6f + random.nextFloat() * 0.3f, false);
        }
    }
}
