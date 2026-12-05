package com.backroomsmod.item;

import com.backroomsmod.sanity.Sanity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/**
 * Almond Water: calms you down. Clears darkness/nausea/blindness and gives a short regen.
 * Also restores 35 sanity.
 */
public class AlmondWaterItem extends Item {
    private final float sanity;
    private final int regenLevel;

    public AlmondWaterItem(Settings settings) {
        this(settings, 35f, 0);
    }

    /** Golden Almond Water: full sanity and a stronger regen. */
    public AlmondWaterItem(Settings settings, float sanity, int regenLevel) {
        super(settings);
        this.sanity = sanity;
        this.regenLevel = regenLevel;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) {
            user.removeStatusEffect(StatusEffects.DARKNESS);
            user.removeStatusEffect(StatusEffects.NAUSEA);
            user.removeStatusEffect(StatusEffects.BLINDNESS);
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120 + regenLevel * 100, regenLevel));
            if (user instanceof ServerPlayerEntity player) Sanity.add(player, sanity);
        }
        ItemStack result = super.finishUsing(stack, world, user);
        if (result.isEmpty()) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (user instanceof PlayerEntity player && !player.getAbilities().creativeMode) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().insertStack(bottle)) {
                player.dropItem(bottle, false);
            }
        }
        return result;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public SoundEvent getEatSound() {
        return SoundEvents.ENTITY_GENERIC_DRINK;
    }

    @Override
    public SoundEvent getDrinkSound() {
        return SoundEvents.ENTITY_GENERIC_DRINK;
    }
}
