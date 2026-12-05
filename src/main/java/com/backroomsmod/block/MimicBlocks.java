package com.backroomsmod.block;

import com.backroomsmod.ModSounds;
import com.backroomsmod.company.Advancements;
import com.backroomsmod.entity.Jumpscares;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.sanity.Sanity;
import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.LevelTransitions;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Things that pretend to be furniture. */
public final class MimicBlocks {

    /**
     * Looks like a Supply Crate. The stencil on the side is a little off. Open it and it bites,
     * then coughs up what it swallowed.
     */
    public static class MimicCrate extends Block {
        public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

        public MimicCrate(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
                world.removeBlock(pos, false);
                sp.damage(sw.getDamageSources().generic(), 6f);
                Sanity.add(sp, -10f);
                Jumpscares.send(sp, "crate");
                sw.playSound(null, pos, ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.2f, 1.4f);
                ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(ModItems.PAY_CHIT, 1 + sw.random.nextInt(2)));
                ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(ModItems.ALMOND_WATER));
                Advancements.grant(sp, "bitten");
            }
            return ActionResult.success(world.isClient);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }
    }

    /**
     * Looks like an Exit Door, but its sign glows orange instead of green. It doesn't take you
     * deeper. It bites, and throws you back up a level.
     */
    public static class MimicDoor extends ExitDoorBlock {
        public MimicDoor(Settings settings) {
            super(settings);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
                sp.damage(sw.getDamageSources().generic(), 4f);
                Jumpscares.send(sp, "door");
                sw.playSound(null, pos, ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.2f, 0.8f);
                Advancements.grant(sp, "bitten");
                BackroomsLevel level = BackroomsLevel.of(world);
                BackroomsLevel back = level == null ? BackroomsLevel.LEVEL0 : level.previous();
                sp.getServer().execute(() -> LevelTransitions.send(sp, back, "message.threshold.mimic_door"));
            }
            return ActionResult.success(world.isClient);
        }
    }

    private MimicBlocks() {}
}
