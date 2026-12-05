package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The Ceiling Watcher: hangs head-down from the ceiling, perfectly still. Walk past and you're
 * fine. Stand still underneath it and it drops on you. After a while it climbs back up.
 * Tell: look up.
 */
public class CeilingWatcherEntity extends HostileEntity implements SanityDrainer {
    private static final TrackedData<Boolean> HANGING =
            DataTracker.registerData(CeilingWatcherEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private int stillTicks;
    private int huntTicks;
    private int attackCooldown;

    public CeilingWatcherEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 5;
        setNoGravity(true);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.33)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(HANGING, true);
    }

    public boolean isHanging() {
        return dataTracker.get(HANGING);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (isHanging()) {
            setVelocity(0, 0, 0);
            ServerPlayerEntity below = null;
            for (ServerPlayerEntity p : world.getPlayers()) {
                if (p.isSpectator() || p.isCreative()) continue;
                double dx = p.getX() - getX(), dz = p.getZ() - getZ();
                if (dx * dx + dz * dz < 2.5 && p.getY() < getY()) below = p;
            }
            boolean still = below != null && below.getVelocity().horizontalLengthSquared() < 0.002;
            stillTicks = still ? stillTicks + 1 : Math.max(0, stillTicks - 2);
            if (stillTicks > 30 && below != null) drop(world, below);
            return;
        }
        PlayerEntity target = world.getClosestPlayer(this, 32);
        if (target == null || target.isCreative() || --huntTicks <= 0) {
            climb(world);
            return;
        }
        getNavigation().startMovingTo(target, 1.25);
        if (attackCooldown <= 0 && squaredDistanceTo(target) < 3.5) {
            attackCooldown = 15;
            tryAttack(target);
        }
    }

    private void drop(ServerWorld world, ServerPlayerEntity target) {
        dataTracker.set(HANGING, false);
        setNoGravity(false);
        huntTicks = 200;
        stillTicks = 0;
        Jumpscares.send(target, "mimic");
        world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.3f, 1.6f);
    }

    /** Back up to the ceiling above wherever it is now. */
    private void climb(ServerWorld world) {
        BlockPos.Mutable p = getBlockPos().mutableCopy();
        for (int i = 0; i < 12 && world.getBlockState(p.up()).isAir(); i++) p.move(0, 1, 0);
        if (!world.getBlockState(p.up()).isAir()) {
            refreshPositionAndAngles(getX(), p.getY() + 1 - getHeight(), getZ(), getYaw(), 0f);
            getNavigation().stop();
            dataTracker.set(HANGING, true);
            setNoGravity(true);
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isOf(DamageTypes.IN_WALL) || source.isOf(DamageTypes.FALL)) return false;
        if (isHanging() && source.getAttacker() instanceof ServerPlayerEntity p && getWorld() instanceof ServerWorld w) drop(w, p);
        return super.damage(source, amount);
    }

    @Override
    public boolean isPushable() {
        return !isHanging();
    }

    @Override
    public float sanityDrain() {
        return isHanging() ? 0.2f : 0.9f;
    }

    @Override
    public double drainRadius() {
        return 10;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Hanging", isHanging());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        boolean hanging = !nbt.contains("Hanging") || nbt.getBoolean("Hanging");
        dataTracker.set(HANGING, hanging);
        setNoGravity(hanging);
    }
}
