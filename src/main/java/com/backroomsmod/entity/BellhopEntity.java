package com.backroomsmod.entity;

import com.backroomsmod.ModSounds;
import com.backroomsmod.item.ModItems;
import com.backroomsmod.sanity.Sanity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * The Bellhop: polite, tireless, smiling. "Your room is ready." He follows you down the hotel
 * corridors, and if he catches you, he shows you to your room — a dark one, somewhere else.
 * Tip him a pay chit and he'll thank you and leave you be.
 */
public class BellhopEntity extends HostileEntity implements SanityDrainer {
    public static final int LINES = 6;
    private int chatCooldown = 40;

    public BellhopEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 60.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initGoals() {}

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (!(world.getClosestPlayer(getX(), getY(), getZ(), 32, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR)
                instanceof ServerPlayerEntity target)) {
            if (age > 2400) discard();
            return;
        }
        getNavigation().startMovingTo(target, 1.0);
        getLookControl().lookAt(target, 30f, 30f);
        if (--chatCooldown <= 0 && squaredDistanceTo(target) < 14 * 14) {
            chatCooldown = 160 + random.nextInt(160);
            target.sendMessage(Text.translatable("bellhop.threshold." + random.nextInt(LINES)).formatted(Formatting.GOLD, Formatting.ITALIC), true);
        }
        if (squaredDistanceTo(target) < 2.0) showToRoom(world, target);
    }

    /** "Right this way." Into a dark room, a few corridors over. */
    private void showToRoom(ServerWorld world, ServerPlayerEntity player) {
        int rx = Math.floorDiv(player.getBlockX(), 6) + random.nextInt(21) - 10;
        int row = Math.floorDiv(player.getBlockZ(), 10) + random.nextInt(5) - 2;
        double x = rx * 6 + 3.5, z = row * 10 + 6.5;
        player.teleport(world, x, 2, z, player.getYaw(), player.getPitch());
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0), this);
        Sanity.add(player, -15f);
        player.sendMessage(Text.translatable("bellhop.threshold.room").formatted(Formatting.GOLD, Formatting.ITALIC), true);
        world.playSound(null, player.getBlockPos(), ModSounds.GIGGLE, SoundCategory.HOSTILE, 0.6f, 0.5f);
        discard();
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!stack.isOf(ModItems.PAY_CHIT)) return ActionResult.PASS;
        if (!getWorld().isClient) { // a tip
            if (!player.getAbilities().creativeMode) stack.decrement(1);
            player.sendMessage(Text.translatable("bellhop.threshold.tipped").formatted(Formatting.GOLD, Formatting.ITALIC), true);
            ItemStack gift = new ItemStack(ModItems.ALMOND_WATER);
            if (!player.getInventory().insertStack(gift)) player.dropItem(gift, false);
            discard();
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return super.damage(source, amount * 0.25f); // he takes it very well
    }

    @Override
    public float sanityDrain() {
        return 0.3f;
    }

    @Override
    public double drainRadius() {
        return 12;
    }
}
