package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Looks like the Wanderer. The tells: its eyes are wrong, it doesn't wander, and it never
 * takes its eyes off you. Try to trade with it and find out.
 */
public class WandererMimicEntity extends HostileEntity implements SanityDrainer {
    private boolean revealed;
    private int attackCooldown;

    public WandererMimicEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 5;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 35.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (!(world.getClosestPlayer(getX(), getY(), getZ(), 32, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR)
                instanceof ServerPlayerEntity target)) return;
        getLookControl().lookAt(target, 360f, 360f);
        if (!revealed) return;
        getNavigation().startMovingTo(target, 1.4);
        if (attackCooldown <= 0 && squaredDistanceTo(target) < 4.0) {
            attackCooldown = 15;
            tryAttack(target);
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (getWorld() instanceof ServerWorld world && player instanceof ServerPlayerEntity sp) reveal(world, sp);
        return ActionResult.success(getWorld().isClient);
    }

    private void reveal(ServerWorld world, ServerPlayerEntity player) {
        if (revealed) return;
        revealed = true;
        Jumpscares.send(player, "mimic");
        world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.4f, 0.9f);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof ServerPlayerEntity p && getWorld() instanceof ServerWorld w) reveal(w, p);
        return super.damage(source, amount);
    }

    @Override
    public float sanityDrain() {
        return revealed ? 0.8f : 0.15f;
    }

    @Override
    public double drainRadius() {
        return 12;
    }
}
