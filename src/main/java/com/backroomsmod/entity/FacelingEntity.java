package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import com.backroomsmod.item.FlashlightItem;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.World;

/**
 * The Faceling: a pale, faceless person drifting through the halls, minding its own business.
 * It ignores you. Unless you shine a light in its face.
 */
public class FacelingEntity extends HostileEntity implements SanityDrainer {
    private PlayerEntity angryAt;
    private int angryTicks;
    private int attackCooldown;

    public FacelingEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 4;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 26.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (!p.isCreative() && !FlashlightItem.litStack(p).isEmpty() && Vision.isLookingAt(p, this, 0.95, 16)) {
                if (angryTicks <= 0) world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 0.8f, 1.8f);
                angryAt = p;
                angryTicks = 160;
            }
        }
        if (angryTicks > 0 && angryAt != null && angryAt.isAlive()) {
            angryTicks--;
            getNavigation().startMovingTo(angryAt, 1.6);
            if (attackCooldown <= 0 && squaredDistanceTo(angryAt) < 3.5) {
                attackCooldown = 15;
                tryAttack(angryAt);
            }
            return;
        }
        if (getNavigation().isIdle() && random.nextInt(80) == 0) { // just wandering
            getNavigation().startMovingTo(getX() + random.nextInt(17) - 8, getY(), getZ() + random.nextInt(17) - 8, 0.6);
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity p) {
            angryAt = p;
            angryTicks = 200;
        }
        return super.damage(source, amount);
    }

    @Override
    public float sanityDrain() {
        return angryTicks > 0 ? 0.9f : 0.1f;
    }

    @Override
    public double drainRadius() {
        return 12;
    }
}
