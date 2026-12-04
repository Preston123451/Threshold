package com.backroomsmod.block;

import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.entity.SeatEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/** An office chair you can sit in (right-click). Sitting slowly calms you down. */
public class OfficeChairBlock extends FurnitureBlock {
    public OfficeChairBlock(Settings settings) {
        super(settings,
                new double[]{2, 0, 2, 14, 8, 14},
                new double[]{3, 8, 12, 13, 20, 14});
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (player.hasVehicle() || player.isSneaking()) return ActionResult.PASS;
        if (!world.isClient) {
            if (!world.getEntitiesByClass(SeatEntity.class, new Box(pos), e -> true).isEmpty()) {
                return ActionResult.CONSUME; // someone is already sitting here
            }
            SeatEntity seat = ModEntities.SEAT.create(world);
            if (seat == null) return ActionResult.PASS;
            seat.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                    state.get(FACING).asRotation(), 0f);
            world.spawnEntity(seat);
            player.setYaw(state.get(FACING).asRotation());
            player.startRiding(seat);
        }
        return ActionResult.success(world.isClient);
    }
}
