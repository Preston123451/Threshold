package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.World;

/**
 * The Hound: blind, hunts by sound. It locks on to anyone sprinting within 40 blocks, or
 * anyone walking (not sneaking) close by. Sneak and keep your distance and it loses you.
 */
public class HoundEntity extends HostileEntity implements SanityDrainer {
    private PlayerEntity target;
    private int aggroTicks;
    private int attackCooldown;

    public HoundEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 3;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.46)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;

        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            double d = player.squaredDistanceTo(this);
            boolean loud = (player.isSprinting() && d < 40 * 40) || (!player.isSneaking() && d < 7 * 7);
            if (loud) {
                if (aggroTicks <= 0) {
                    world.playSound(null, getBlockPos(), ModSounds.HOUND_GROWL, SoundCategory.HOSTILE, 1.4f, 0.9f + random.nextFloat() * 0.2f);
                }
                target = player;
                aggroTicks = 100;
            }
        }

        if (aggroTicks > 0 && target != null && target.isAlive() && target.getWorld() == world) {
            aggroTicks--;
            getNavigation().startMovingTo(target, 1.0);
            getLookControl().lookAt(target, 30f, 30f);
            setSprinting(true);
            if (attackCooldown <= 0 && squaredDistanceTo(target) < 4.0) {
                attackCooldown = 20;
                tryAttack(target);
            }
        } else {
            target = null;
            setSprinting(false);
            if (getNavigation().isIdle() && random.nextInt(60) == 0) {
                getNavigation().startMovingTo(getX() + random.nextInt(17) - 8, getY(), getZ() + random.nextInt(17) - 8, 0.5);
            }
        }
    }

    @Override
    public float sanityDrain() {
        return aggroTicks > 0 ? 0.6f : 0.1f;
    }

    @Override
    public double drainRadius() {
        return 16;
    }
}
