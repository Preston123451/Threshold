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
 * Right-click (or press G with it anywhere in your inventory) to switch on/off. The durability bar is the battery: it drains while on and is
 * recharged with a Battery. The actual light is placed by {@link FlashlightLights}.
 */
public class FlashlightItem extends Item {
    /** How far the beam reaches and how bright its light is (light level 0-15). */
    public final double range;
    public final int brightness;

    public FlashlightItem(Settings settings) {
        this(settings, 14.0, 13);
    }

    public FlashlightItem(Settings settings, double range, int brightness) {
        super(settings);
        this.range = range;
        this.brightness = brightness;
    }

    public static boolean isOn(ItemStack stack) {
        return stack.getItem() instanceof FlashlightItem
                && stack.getOrDefault(ModComponents.FLASHLIGHT_ON, false)
                && stack.getDamage() < stack.getMaxDamage();
    }

    /** A switched-on flashlight anywhere on the player (it's clipped to the bodycam), or EMPTY. */
    public static ItemStack litStack(PlayerEntity player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (isOn(inv.getStack(i))) return inv.getStack(i);
        }
        return ItemStack.EMPTY;
    }

    public static void setOn(PlayerEntity player, ItemStack stack, boolean on) {
        stack.set(ModComponents.FLASHLIGHT_ON, on);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.PLAYERS,
                0.5f, on ? 1.5f : 1.1f);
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
        if (on) { // only one light at a time
            ItemStack other = litStack(user);
            if (!other.isEmpty() && other != stack) other.set(ModComponents.FLASHLIGHT_ON, false);
        }
        if (!world.isClient) setOn(user, stack, on);
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false; // don't bob the item every time the battery ticks down
    }
}
