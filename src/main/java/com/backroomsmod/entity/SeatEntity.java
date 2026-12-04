package com.backroomsmod.entity;

import com.backroomsmod.block.FurnitureBlock;
import com.backroomsmod.block.OfficeChairBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Invisible entity a player rides while sitting in a chair. Removes itself when empty. */
public class SeatEntity extends Entity {
    public SeatEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
        setInvisible(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;
        boolean onChair = getWorld().getBlockState(getBlockPos()).getBlock() instanceof OfficeChairBlock;
        if (!hasPassengers() || !onChair) discard();
    }

    @Override
    protected Vec3d getPassengerAttachmentPos(Entity passenger, EntityDimensions dimensions, float scaleFactor) {
        return Vec3d.ZERO;
    }

    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        BlockState state = getWorld().getBlockState(getBlockPos());
        if (state.getBlock() instanceof OfficeChairBlock) {
            BlockPos front = getBlockPos().offset(state.get(FurnitureBlock.FACING));
            if (getWorld().getBlockState(front).getCollisionShape(getWorld(), front).isEmpty()) {
                return Vec3d.ofBottomCenter(front);
            }
        }
        return new Vec3d(getX(), getBlockPos().getY() + 1.3, getZ());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {}

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
