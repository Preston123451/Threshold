package com.backroomsmod.block;

import com.backroomsmod.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

/**
 * Ceiling light that randomly flickers off for a few ticks. Broken lights stay dark.
 */
public class FluorescentLightBlock extends Block {
    public static final BooleanProperty LIT = Properties.LIT;
    public static final BooleanProperty BROKEN = BooleanProperty.of("broken");

    public FluorescentLightBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LIT, true).with(BROKEN, false));
    }

    public static int lightLevel(BlockState state) {
        return state.get(LIT) && !state.get(BROKEN) ? 15 : 0;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT, BROKEN);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(BROKEN) && state.get(LIT) && random.nextInt(3) == 0) {
            flickerOff(state, world, pos, random);
        }
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(BROKEN)) return;
        if (!state.get(LIT)) {
            world.setBlockState(pos, state.with(LIT, true), Block.NOTIFY_ALL);
            // Sometimes it stutters a few more times before settling.
            if (random.nextInt(3) == 0) {
                world.scheduleBlockTick(pos, this, 2 + random.nextInt(4));
            }
        } else {
            flickerOff(state, world, pos, random);
        }
    }

    private void flickerOff(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        world.setBlockState(pos, state.with(LIT, false), Block.NOTIFY_ALL);
        world.playSound(null, pos, ModSounds.LIGHT_FLICKER, SoundCategory.BLOCKS,
                0.6f, 0.9f + random.nextFloat() * 0.2f);
        world.scheduleBlockTick(pos, this, 2 + random.nextInt(10));
    }
}
