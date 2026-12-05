package com.backroomsmod.entity;

import com.backroomsmod.block.FluorescentLightBlock;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.item.FlashlightItem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * The Flicker: a shadow that eats light. Fluorescent lights near it stutter and die as it
 * passes, so it always walks in darkness. It can only hurt you in the dark. Pin it in your
 * flashlight beam and it can't move.
 */
public class FlickerEntity extends HostileEntity implements SanityDrainer {
    private int attackCooldown;

    public FlickerEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 6;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient && random.nextInt(2) == 0) {
            getWorld().addParticle(ParticleTypes.SQUID_INK, getParticleX(0.5), getRandomBodyY(), getParticleZ(0.5), 0, 0.01, 0);
        }
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (age % 10 == 0) eatLight(world);
        PlayerEntity target = world.getClosestPlayer(getX(), getY(), getZ(), 32, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR);
        if (target == null) {
            if (age > 2400) discard();
            return;
        }
        if (!FlashlightItem.litStack(target).isEmpty() && Vision.isLookingAt(target, this, 0.93, 18)) {
            getNavigation().stop(); // pinned in the beam
            return;
        }
        getNavigation().startMovingTo(target, 1.0);
        boolean dark = world.getLightLevel(LightType.BLOCK, target.getBlockPos().up()) < 6;
        if (dark && attackCooldown <= 0 && squaredDistanceTo(target) < 3.0) {
            attackCooldown = 20;
            tryAttack(target);
        }
    }

    /** Lights within a few blocks die (they come back on their own a while later). */
    private void eatLight(ServerWorld world) {
        BlockPos c = getBlockPos();
        for (BlockPos p : BlockPos.iterate(c.add(-5, -2, -5), c.add(5, 6, 5))) {
            BlockState s = world.getBlockState(p);
            if (s.isOf(ModBlocks.FLUORESCENT_LIGHT) && s.get(FluorescentLightBlock.LIT) && !s.get(FluorescentLightBlock.BROKEN)) {
                world.setBlockState(p, s.with(FluorescentLightBlock.LIT, false), 3);
                world.scheduleBlockTick(p.toImmutable(), ModBlocks.FLUORESCENT_LIGHT, 100 + random.nextInt(100));
            }
        }
    }

    @Override
    public float sanityDrain() {
        return 0.8f;
    }

    @Override
    public double drainRadius() {
        return 14;
    }
}
