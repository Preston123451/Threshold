package com.backroomsmod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Camera Man: a figure in a grey suit with a camera where its head should be. You can't
 * see it — it only shows up in the bodycam's static glitches. It follows you at a distance,
 * filming you back. Your camera still records it, so you can get footage of something you
 * never actually saw. Get close and it's somewhere else.
 */
public class CameraManEntity extends HostileEntity implements SanityDrainer {
    public CameraManEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (!(world.getClosestPlayer(getX(), getY(), getZ(), 48, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR)
                instanceof ServerPlayerEntity target)) {
            if (age > 1200) discard();
            return;
        }
        getLookControl().lookAt(target, 360f, 360f);
        double d = Math.sqrt(squaredDistanceTo(target));
        if (d < 6) { // never lets you reach it
            Vec3d back = target.getPos().subtract(target.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(16));
            if (!teleport(back.x, back.y + 1, back.z, false)) discard();
            return;
        }
        if (d > 20) getNavigation().startMovingTo(target, 0.9);
        else if (d < 12) getNavigation().stop();
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return false; // you can't hit what isn't there
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public float sanityDrain() {
        return 0.25f;
    }

    @Override
    public double drainRadius() {
        return 24;
    }
}
