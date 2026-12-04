package com.backroomsmod.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Right-click with a flashlight in your other hand to fully recharge it. */
public class BatteryItem extends Item {
    public BatteryItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack battery = user.getStackInHand(hand);
        ItemStack flashlight = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
        if (!(flashlight.getItem() instanceof FlashlightItem)) {
            if (!world.isClient) {
                user.sendMessage(Text.translatable("message.backrooms.battery_hint").formatted(Formatting.GRAY), true);
            }
            return TypedActionResult.pass(battery);
        }
        if (flashlight.getDamage() == 0) return TypedActionResult.pass(battery);
        flashlight.setDamage(0);
        if (!user.getAbilities().creativeMode) battery.decrement(1);
        world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.PLAYERS, 0.5f, 1.8f);
        return TypedActionResult.success(battery, world.isClient());
    }
}
