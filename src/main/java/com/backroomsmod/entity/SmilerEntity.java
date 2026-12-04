package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import com.backroomsmod.item.FlashlightItem;
import com.backroomsmod.sanity.Sanity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * The Smiler: a glowing grin that lives in the dark and drifts through walls toward anyone
 * standing in darkness. Light is its weakness: shine a lit flashlight on it and it's gone,
 * and it can't exist in a well-lit spot.
 */
public class SmilerEntity extends HostileEntity implements SanityDrainer {
    private int attackCooldown;

    public SmilerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        setNoGravity(true);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    public void tick() {
        this.noClip = true;
        super.tick();
        this.noClip = true;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (world.getLightLevel(LightType.BLOCK, getBlockPos()) >= 9) { // can't exist in the light
            vanish(world);
            return;
        }

        ServerPlayerEntity target = null;
        double best = 32 * 32;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            double d = player.squaredDistanceTo(this);
            if (d > best) continue;
            if (!FlashlightItem.litStack(player).isEmpty() && Vision.isLookingAt(player, this, 0.93, 16)) {
                vanish(world); // caught in the beam
                return;
            }
            boolean inDark = world.getLightLevel(LightType.BLOCK, BlockPos.ofFloored(player.getEyePos())) < 6
                    && FlashlightItem.litStack(player).isEmpty();
            if (inDark) {
                best = d;
                target = player;
            }
        }
        if (target == null) {
            setVelocity(getVelocity().multiply(0.8));
            return;
        }

        Vec3d to = target.getEyePos().subtract(0, 0.4, 0).subtract(getPos().add(0, getHeight() / 2, 0));
        double dist = to.length();
        setVelocity(to.multiply(0.15 / Math.max(dist, 0.001)));
        lookAtEntity(target, 360f, 360f);

        if (dist < 1.4 && attackCooldown <= 0) {
            attackCooldown = 40;
            if (tryAttack(target)) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0), this);
                Sanity.add(target, -15f);
                Jumpscares.send(target, "smiler");
                world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.5f, 1.0f);
                vanish(world);
            }
        }
    }

    private void vanish(ServerWorld world) {
        world.playSound(null, getBlockPos(), ModSounds.VANISH, SoundCategory.HOSTILE, 0.8f, 1.3f);
        discard();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.isOf(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {}

    @Override
    public float sanityDrain() {
        return 0.5f;
    }

    @Override
    public double drainRadius() {
        return 10;
    }
}
