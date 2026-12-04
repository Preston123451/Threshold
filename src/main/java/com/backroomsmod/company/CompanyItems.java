package com.backroomsmod.company;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Items issued by Threshold Recovery Corp. */
public final class CompanyItems {
    /** Right-click to request a deployment into the Backrooms. Reusable. */
    public static class DeploymentPager extends Item {
        public DeploymentPager(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (user instanceof ServerPlayerEntity player) Company.requestDeployment(player);
            user.getItemCooldownManager().set(this, 100);
            return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
        }
    }

    /** Right-click to read the TRC field briefing. */
    public static class MissionBriefing extends Item {
        public static final int LINES = 9;

        public MissionBriefing(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            if (!world.isClient) {
                for (int i = 0; i < LINES; i++) {
                    user.sendMessage(Text.translatable("briefing.backrooms." + i)
                            .formatted(i == 0 ? Formatting.GOLD : Formatting.GRAY), false);
                }
                world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1f, 1f);
            }
            return TypedActionResult.success(user.getStackInHand(hand), world.isClient());
        }
    }

    private CompanyItems() {}
}
