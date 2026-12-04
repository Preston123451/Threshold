package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * The Stalker: a tall, thin shape that only moves while nobody is looking at it.
 * Can't be hurt by normal means. Look away and it closes the distance.
 */
public class StalkerEntity extends HostileEntity implements SanityDrainer {
    private static final double SEE_RANGE = 64.0;
    private int attackCooldown;

    public StalkerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.36)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, SEE_RANGE)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initGoals() {
        // Movement is handled manually in mobTick so it can freeze when observed.
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (attackCooldown > 0) attackCooldown--;

        if (isObserved()) {
            // Frozen in place, like a statue.
            getNavigation().stop();
            setVelocity(0, getVelocity().y, 0);
            setSprinting(false);
            return;
        }

        PlayerEntity target = getWorld().getClosestPlayer(getX(), getY(), getZ(), SEE_RANGE,
                EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR);
        if (target == null) {
            getNavigation().stop();
            return;
        }

        getLookControl().lookAt(target, 30f, 30f);
        getNavigation().startMovingTo(target, 1.0);

        if (attackCooldown <= 0 && squaredDistanceTo(target) < 2.6) {
            attackCooldown = 20;
            if (tryAttack(target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0), this);
                getWorld().playSound(null, getBlockPos(), ModSounds.STALKER_ATTACK, SoundCategory.HOSTILE,
                        1.0f, 0.8f + random.nextFloat() * 0.3f);
            }
        }
    }

    /** True if any non-spectator player within range has it on screen with a clear line of sight. */
    public boolean isObserved() {
        if (!(getWorld() instanceof ServerWorld world)) return false;
        for (var player : world.getPlayers()) {
            if (player.isSpectator() || player.squaredDistanceTo(this) > SEE_RANGE * SEE_RANGE) continue;
            if (player.hasStatusEffect(StatusEffects.BLINDNESS)) continue;
            Vec3d look = player.getRotationVec(1.0f).normalize();
            Vec3d toMe = new Vec3d(getX() - player.getX(), getBodyY(0.6) - player.getEyeY(), getZ() - player.getZ());
            double dist = toMe.length();
            if (dist < 0.01) return true;
            // ~55 degree cone: roughly what's on screen at normal FOV.
            if (look.dotProduct(toMe.multiply(1.0 / dist)) > 0.57 && player.canSee(this)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        // Only creative players can get rid of it by hand.
        return !source.isSourceCreativePlayer();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 0.0f;
    }

    @Override
    public float sanityDrain() {
        return 0.8f;
    }

    @Override
    public double drainRadius() {
        return 16;
    }
}
