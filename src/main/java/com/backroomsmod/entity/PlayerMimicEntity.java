package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Optional;
import java.util.UUID;

/**
 * The Player Mimic: wears the skin and name of a nearby player. It keeps its distance and
 * watches. The tells: its name tag is grey, it makes no footstep sounds, and it never looks
 * away. Get too close for too long, or hit it, and it stops pretending.
 */
public class PlayerMimicEntity extends HostileEntity implements SanityDrainer {
    private static final TrackedData<Optional<UUID>> COPIED =
            DataTracker.registerData(PlayerMimicEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private static final TrackedData<Boolean> REVEALED =
            DataTracker.registerData(PlayerMimicEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private int closeTicks;
    private int attackCooldown;

    public PlayerMimicEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 5;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.28)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(COPIED, Optional.empty());
        builder.add(REVEALED, false);
    }

    public Optional<UUID> getCopied() {
        return dataTracker.get(COPIED);
    }

    public boolean isRevealed() {
        return dataTracker.get(REVEALED);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (attackCooldown > 0) attackCooldown--;
        if (!(world.getClosestPlayer(getX(), getY(), getZ(), 40, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR)
                instanceof ServerPlayerEntity target)) {
            getNavigation().stop();
            return;
        }
        if (getCopied().isEmpty()) disguiseAs(target);
        getLookControl().lookAt(target, 360f, 360f); // tell: it never looks away
        double dist = Math.sqrt(squaredDistanceTo(target));

        if (isRevealed()) {
            getNavigation().startMovingTo(target, 1.45);
            if (attackCooldown <= 0 && dist < 2.0) {
                attackCooldown = 14;
                tryAttack(target);
            }
            return;
        }
        if (dist > 10) getNavigation().startMovingTo(target, 0.8);
        else if (dist < 7) getNavigation().stop();
        closeTicks = dist < 3.5 ? closeTicks + 1 : Math.max(0, closeTicks - 1);
        if (closeTicks > 40) reveal(world, target);
    }

    private void disguiseAs(PlayerEntity player) {
        dataTracker.set(COPIED, Optional.of(player.getUuid()));
        // Tell: a real name tag is white. This one is grey.
        setCustomName(Text.literal(player.getGameProfile().getName()).formatted(Formatting.GRAY));
        setCustomNameVisible(true);
    }

    private void reveal(ServerWorld world, PlayerEntity target) {
        if (isRevealed()) return;
        dataTracker.set(REVEALED, true);
        setCustomName(Text.literal("???").formatted(Formatting.DARK_RED, Formatting.OBFUSCATED));
        world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.4f, 0.6f);
        if (target instanceof ServerPlayerEntity sp) Jumpscares.send(sp, "mimic");
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.getAttacker() instanceof PlayerEntity player && getWorld() instanceof ServerWorld world) {
            reveal(world, player);
        }
        return super.damage(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Tell: no footsteps.
    }

    @Override
    public float sanityDrain() {
        return isRevealed() ? 1.0f : 0.2f;
    }

    @Override
    public double drainRadius() {
        return 16;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        getCopied().ifPresent(id -> nbt.putUuid("Copied", id));
        nbt.putBoolean("Revealed", isRevealed());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Copied")) dataTracker.set(COPIED, Optional.of(nbt.getUuid("Copied")));
        dataTracker.set(REVEALED, nbt.getBoolean("Revealed"));
    }
}
