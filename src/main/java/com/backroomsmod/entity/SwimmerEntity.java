package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Swimmer: a pale, stretched shape lying on the bottom of the pools. It ignores you on dry
 * tile. Get in the water and it glides up under you and pulls you down.
 */
public class SwimmerEntity extends HostileEntity implements SanityDrainer {
    private int grabCooldown;

    public SwimmerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 5;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 3.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (grabCooldown > 0) grabCooldown--;
        setAir(getMaxAir()); // it lives down there
        setNoGravity(isTouchingWater());
        ServerPlayerEntity target = null;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (!p.isCreative() && !p.isSpectator() && p.isTouchingWater() && p.squaredDistanceTo(this) < 20 * 20) target = p;
        }
        if (target == null) { // settle on the bottom
            if (isTouchingWater()) setVelocity(getVelocity().multiply(0.8).add(0, -0.02, 0));
            return;
        }
        Vec3d to = target.getPos().subtract(getPos());
        setVelocity(to.normalize().multiply(0.16));
        lookAtEntity(target, 360f, 360f);
        if (grabCooldown <= 0 && to.lengthSquared() < 2.2) {
            grabCooldown = 40;
            tryAttack(target);
            target.setVelocity(target.getVelocity().add(0, -0.9, 0)); // dragged under
            target.velocityModified = true;
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2), this);
            target.setAir(Math.max(0, target.getAir() - 120));
            world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 0.8f, 0.5f);
        }
    }

    @Override
    public float sanityDrain() {
        return 0.4f;
    }

    @Override
    public double drainRadius() {
        return 10;
    }
}
