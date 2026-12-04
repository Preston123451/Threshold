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
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * The Party Guest: bright yellow, painted-on smile, always so happy to see you. It follows
 * at a polite distance and invites you to the party. Hit it, or let it get too close for too
 * long, and the party starts.
 */
public class PartyGuestEntity extends HostileEntity implements SanityDrainer {
    public static final int LINES = 8;
    private boolean hostile;
    private int closeTicks;
    private int chatCooldown = 60;
    private int attackCooldown;

    public PartyGuestEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 5;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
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
                instanceof ServerPlayerEntity target)) {
            getNavigation().stop();
            return;
        }
        getLookControl().lookAt(target, 30f, 30f);
        double dist = Math.sqrt(squaredDistanceTo(target));

        if (hostile) {
            getNavigation().startMovingTo(target, 1.5);
            if (attackCooldown <= 0 && dist < 2.0) {
                attackCooldown = 15;
                tryAttack(target);
            }
            return;
        }

        if (dist > 6) getNavigation().startMovingTo(target, 0.9);
        else if (dist < 4) getNavigation().stop();

        closeTicks = dist < 2.3 ? closeTicks + 1 : Math.max(0, closeTicks - 1);
        if (closeTicks > 60) startParty(world, target);

        if (--chatCooldown <= 0 && dist < 14) {
            chatCooldown = 200 + random.nextInt(200);
            target.sendMessage(Text.translatable("party.backrooms." + random.nextInt(LINES))
                    .formatted(Formatting.YELLOW), true);
            world.playSound(null, getBlockPos(), ModSounds.GIGGLE, SoundCategory.HOSTILE, 0.7f, 1.0f + random.nextFloat() * 0.3f);
        }
    }

    private void startParty(ServerWorld world, PlayerEntity target) {
        if (hostile) return;
        hostile = true;
        world.playSound(null, getBlockPos(), ModSounds.GIGGLE, SoundCategory.HOSTILE, 1.5f, 0.6f);
        target.sendMessage(Text.translatable("party.backrooms.hostile").formatted(Formatting.RED, Formatting.BOLD), true);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity player && getWorld() instanceof ServerWorld world) {
            startParty(world, player);
        }
        return super.damage(source, amount);
    }

    @Override
    public float sanityDrain() {
        return hostile ? 1.0f : 0.3f;
    }

    @Override
    public double drainRadius() {
        return 12;
    }
}
