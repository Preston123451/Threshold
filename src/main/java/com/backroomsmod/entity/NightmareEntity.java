package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import com.backroomsmod.company.Company;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.LevelTransitions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The Nightmare: what followed you out. It only hunts the player it's haunting. Each time it
 * grabs you it tightens its grip; the third time, it drags you back into the Backrooms.
 * Kill it and you're safe until tomorrow night. Survive until dawn and it fades.
 */
public class NightmareEntity extends HostileEntity {
    private int tier;
    @Nullable
    private UUID owner;
    private int grabs;
    private int grabCooldown;

    public NightmareEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 20;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 60.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.31)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 2.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    /** Tougher, faster and grabbier the more times its victim has escaped (0-4). */
    public void setTier(int tier) {
        this.tier = tier;
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(60 + 20 * tier);
        getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.31 + 0.025 * tier);
        getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(2 + tier);
        setHealth(getMaxHealth());
    }

    private int grabsToDrag() {
        return tier >= 3 ? 2 : 3;
    }

    public void setOwner(ServerPlayerEntity player) {
        this.owner = player.getUuid();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    @Override
    protected void initGoals() {}

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient && random.nextInt(2) == 0) {
            getWorld().addParticle(ParticleTypes.LARGE_SMOKE, getParticleX(0.6), getRandomBodyY(), getParticleZ(0.6), 0, 0.02, 0);
        }
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (grabCooldown > 0) grabCooldown--;
        if (owner == null || !(world.getPlayerByUuid(owner) instanceof ServerPlayerEntity target)
                || !target.isAlive() || target.isSpectator()) {
            discard(); // its victim is gone
            return;
        }
        getNavigation().startMovingTo(target, 1.0);
        getLookControl().lookAt(target, 30f, 30f);
        if (squaredDistanceTo(target) > 48 * 48) { // never lets you get far
            teleportNear(target, 12);
        }
        if (grabCooldown <= 0 && squaredDistanceTo(target) < 3.2) {
            grabCooldown = 40;
            grabs++;
            tryAttack(target);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 80, 0), this);
            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1), this);
            Jumpscares.send(target, "nightmare");
            world.playSound(null, getBlockPos(), ModSounds.JUMPSCARE, SoundCategory.HOSTILE, 1.3f, 0.5f);
            if (grabs >= grabsToDrag()) {
                Company.startDeployment(target);
                LevelTransitions.send(target, BackroomsLevel.LEVEL0, "message.backrooms.dragged");
                discard();
            } else {
                target.sendMessage(Text.translatable("message.backrooms.grip", grabs, grabsToDrag())
                        .formatted(Formatting.DARK_PURPLE), true);
                teleportNear(target, 10); // lets go, comes back
            }
        }
    }

    private void teleportNear(ServerPlayerEntity target, double distance) {
        for (int i = 0; i < 16; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3d p = target.getPos().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            if (teleport(p.x, p.y + 2, p.z, false)) return;
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && random.nextFloat() < 0.3f
                && owner != null && getWorld().getPlayerByUuid(owner) instanceof ServerPlayerEntity target) {
            teleportNear(target, 6); // flickers away
        }
        return hurt;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!getWorld().isClient) {
            dropStack(new ItemStack(ModItems.PAY_CHIT, 2 + tier * 2));
            if (owner != null && getWorld().getPlayerByUuid(owner) instanceof ServerPlayerEntity target) {
                target.sendMessage(Text.translatable("message.backrooms.nightmare_beaten").formatted(Formatting.GREEN), true);
            }
        }
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (owner != null) nbt.putUuid("Owner", owner);
        nbt.putInt("Grabs", grabs);
        nbt.putInt("Tier", tier);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) owner = nbt.getUuid("Owner");
        grabs = nbt.getInt("Grabs");
        tier = nbt.getInt("Tier");
    }
}
