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

/**
 * Right-click to switch on/off. The durability bar is the battery: it drains while on and is
 * recharged with a Battery. The actual light is placed by {@link FlashlightLights}.
 */
public class FlashlightItem extends Item {
    public FlashlightItem(Settings settings) {
        super(settings);
    }

    public static boolean isOn(ItemStack stack) {
        return stack.getItem() instanceof FlashlightItem
                && stack.getOrDefault(ModComponents.FLASHLIGHT_ON, false)
                && stack.getDamage() < stack.getMaxDamage();
    }

    /** The switched-on flashlight the player is holding, or EMPTY. */
    public static ItemStack litStack(PlayerEntity player) {
        if (isOn(player.getMainHandStack())) return player.getMainHandStack();
        if (isOn(player.getOffHandStack())) return player.getOffHandStack();
        return ItemStack.EMPTY;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (stack.getDamage() >= stack.getMaxDamage()) {
            if (!world.isClient) {
                user.sendMessage(Text.translatable("message.backrooms.flashlight_dead").formatted(Formatting.GRAY), true);
            }
            world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.4f, 0.7f);
            return TypedActionResult.fail(stack);
        }
        boolean on = !stack.getOrDefault(ModComponents.FLASHLIGHT_ON, false);
        stack.set(ModComponents.FLASHLIGHT_ON, on);
        world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS, 0.5f, on ? 1.5f : 1.1f);
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false; // don't bob the item every time the battery ticks down
    }
}
