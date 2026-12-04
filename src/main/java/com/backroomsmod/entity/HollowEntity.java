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
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.World;

/**
 * The Hollow: the thing that chases you down Level !. Pale, fast, relentless. It doesn't care
 * if you look at it. It speeds up if you get too far ahead, so keep sprinting.
 */
public class HollowEntity extends HostileEntity implements SanityDrainer {
    private int attackCooldown;
    private int idleTicks;

    public HollowEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 300.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.5)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 96.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (attackCooldown > 0) attackCooldown--;
        PlayerEntity target = getWorld().getClosestPlayer(getX(), getY(), getZ(), 96,
                EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR);
        if (target == null) {
            if (++idleTicks > 100) discard(); // its prey got away
            return;
        }
        idleTicks = 0;
        double distSq = squaredDistanceTo(target);
        getNavigation().startMovingTo(target, distSq > 30 * 30 ? 1.35 : 1.0); // rubber-band
        getLookControl().lookAt(target, 30f, 30f);
        setSprinting(true);

        if (attackCooldown <= 0 && distSq < 3.0) {
            attackCooldown = 15;
            if (tryAttack(target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 1), this);
                getWorld().playSound(null, getBlockPos(), ModSounds.STALKER_ATTACK, SoundCategory.HOSTILE, 1.2f, 0.6f);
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

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public float sanityDrain() {
        return 1.2f;
    }

    @Override
    public double drainRadius() {
        return 24;
    }
}
