package com.backroomsmod.item;

import com.backroomsmod.sanity.Sanity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/** TRC-issue anti-anxiety pills: +20 sanity, quick to take. */
public class CalmPillsItem extends Item {
    public CalmPillsItem(Settings settings) {
        super(settings);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (user instanceof ServerPlayerEntity player) Sanity.add(player, 20f);
        return super.finishUsing(stack, world, user);
    }
}
