package com.backroomsmod.item;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.company.Company;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * VHS tapes left behind by earlier TRC employees. Play one to hear (read) its log. There are
 * 12 to find; TRC pays a bounty for each new one you bring back.
 */
public class VhsTapeItem extends Item {
    public static final int TAPE_COUNT = 12;
    public static final int LINES = 3;

    public static final AttachmentType<List<Integer>> FOUND = AttachmentRegistry.<List<Integer>>builder()
            .persistent(Codec.INT.listOf()).copyOnDeath().initializer(List::of).buildAndRegister(BackroomsMod.id("tapes_found"));

    public VhsTapeItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user instanceof ServerPlayerEntity player) {
            Integer id = stack.get(ModComponents.TAPE_ID);
            List<Integer> found = player.getAttachedOrCreate(FOUND);
            if (id == null) { // prefer a tape this player hasn't heard yet
                List<Integer> unheard = new ArrayList<>();
                for (int i = 0; i < TAPE_COUNT; i++) if (!found.contains(i)) unheard.add(i);
                id = unheard.isEmpty() ? world.random.nextInt(TAPE_COUNT) : unheard.get(world.random.nextInt(unheard.size()));
                stack.set(ModComponents.TAPE_ID, id);
            }
            world.playSound(null, player.getBlockPos(), ModSounds.TAPE, SoundCategory.PLAYERS, 1f, 1f);
            player.sendMessage(Text.translatable("tape.threshold.header", String.format("%02d", id + 1))
                    .formatted(Formatting.RED), false);
            for (int i = 0; i < LINES; i++) {
                player.sendMessage(Text.translatable("tape.threshold." + id + "." + i).formatted(Formatting.GRAY, Formatting.ITALIC), false);
            }
            if (!found.contains(id)) {
                List<Integer> updated = new ArrayList<>(found);
                updated.add(id);
                player.setAttached(FOUND, updated);
                Company.record(player, "tape:" + id);
                player.sendMessage(Text.translatable("tape.threshold.recovered", updated.size(), TAPE_COUNT)
                        .formatted(Formatting.GOLD), true);
            }
            user.getItemCooldownManager().set(this, 60);
        }
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        Integer id = stack.get(ModComponents.TAPE_ID);
        tooltip.add(id == null ? Text.translatable("tape.threshold.unlabeled").formatted(Formatting.DARK_GRAY)
                : Text.translatable("tape.threshold.label", String.format("%02d", id + 1)).formatted(Formatting.GRAY));
    }
}
