package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import com.backroomsmod.sanity.Sanity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Lurker: a faceless figure standing at the far end of a hallway. It never attacks your
 * body, it attacks your mind. Looking at it drains sanity fast. Walk toward it and it's gone.
 * Ignore it and every time you look away it's a few steps closer. If it reaches you...
 */
public class LurkerEntity extends HostileEntity {
    private int unseenTicks;

    public LurkerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 100.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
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
        lookAtEntity(target, 360f, 360f);
        double dist = Math.sqrt(squaredDistanceTo(target));

        if (dist < 2.5) { // it got you
            Sanity.add(target, -35f);
            Jumpscares.send(target, "lurker");
            world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.5f, 0.7f);
            discard();
            return;
        }
        if (Vision.isLookingAt(target, this, 0.85, 48)) {
            Sanity.add(target, -0.06f); // ~1.2 per second while you stare
            unseenTicks = 0;
            if (dist < 9) {
                world.playSound(null, getBlockPos(), ModSounds.VANISH, SoundCategory.HOSTILE, 0.8f, 0.8f);
                discard();
            }
            return;
        }
        if (++unseenTicks >= 50) { // creep closer while you're not looking
            unseenTicks = 0;
            Vec3d dir = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
            double nx = getX() + dir.x * 4, nz = getZ() + dir.z * 4;
            if (world.isSpaceEmpty(this, getBoundingBox().offset(nx - getX(), 0, nz - getZ()))) {
                requestTeleport(nx, getY(), nz);
            }
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return !source.isSourceCreativePlayer();
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
