package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.world.World;

/**
 * The Carpet Crawler: a lump moving under the carpet. It drifts toward the sound of footsteps.
 * Stand still near it and it bursts out to bite, then burrows back under after a while.
 * Tell: the carpet ripples.
 */
public class CarpetCrawlerEntity extends HostileEntity implements SanityDrainer {
    private static final TrackedData<Boolean> BURROWED =
            DataTracker.registerData(CarpetCrawlerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private int surfacedTicks;
    private int stillTicks;
    private int attackCooldown;

    public CarpetCrawlerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 4;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(BURROWED, true);
    }

    public boolean isBurrowed() {
        return dataTracker.get(BURROWED);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (!(world.getClosestPlayer(getX(), getY(), getZ(), 24, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR)
                instanceof ServerPlayerEntity target)) {
            getNavigation().stop();
            return;
        }
        double d = Math.sqrt(squaredDistanceTo(target));
        if (isBurrowed()) {
            boolean moving = target.getVelocity().horizontalLengthSquared() > 0.003;
            if (moving || d > 6) getNavigation().startMovingTo(target, moving ? 0.9 : 0.4); // follows footsteps
            stillTicks = !moving && d < 3 ? stillTicks + 1 : 0;
            if (stillTicks > 25 || d < 1.2) surface(world, target);
            return;
        }
        getNavigation().startMovingTo(target, 1.3);
        if (attackCooldown <= 0 && d < 1.8) {
            attackCooldown = 18;
            tryAttack(target);
        }
        if (--surfacedTicks <= 0) {
            dataTracker.set(BURROWED, true);
            world.playSound(null, getBlockPos(), net.minecraft.sound.SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.HOSTILE, 1f, 0.6f);
        }
    }

    private void surface(ServerWorld world, PlayerEntity target) {
        dataTracker.set(BURROWED, false);
        surfacedTicks = 120;
        stillTicks = 0;
        world.playSound(null, getBlockPos(), ModSounds.HOUND_GROWL, SoundCategory.HOSTILE, 1.3f, 1.4f);
        if (target instanceof ServerPlayerEntity sp) Jumpscares.send(sp, "crate");
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (isBurrowed() && source.getAttacker() instanceof PlayerEntity p && getWorld() instanceof ServerWorld w) surface(w, p);
        return super.damage(source, amount);
    }

    @Override
    protected void playStepSound(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState state) {
        if (!isBurrowed()) super.playStepSound(pos, state);
    }

    @Override
    public float sanityDrain() {
        return isBurrowed() ? 0.15f : 0.7f;
    }

    @Override
    public double drainRadius() {
        return 10;
    }
}
