package com.backroomsmod.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** Scraps left behind by other wanderers. Right-click to read. */
public class TornNoteItem extends Item {
    public static final int NOTE_COUNT = 16;

    public TornNoteItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            Integer id = stack.get(ModComponents.NOTE_ID);
            if (id == null) {
                id = world.random.nextInt(NOTE_COUNT);
                stack.set(ModComponents.NOTE_ID, id);
            }
            user.sendMessage(Text.translatable("note.backrooms." + id).formatted(Formatting.GRAY, Formatting.ITALIC), false);
            world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.8f, 1.0f);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        Integer id = stack.get(ModComponents.NOTE_ID);
        tooltip.add(id == null
                ? Text.translatable("item.backrooms.torn_note.unread").formatted(Formatting.DARK_GRAY)
                : Text.translatable("note.backrooms." + id).formatted(Formatting.GRAY, Formatting.ITALIC));
    }
}
