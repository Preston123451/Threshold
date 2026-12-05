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

    /** Rank 2 gear: forces a noclip one level deeper, right now. Single use. */
    public static class NoclipCharge extends Item {
        public NoclipCharge(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity player) {
                var level = com.backroomsmod.world.BackroomsLevel.of(world);
                var to = level == null ? com.backroomsmod.world.BackroomsLevel.LEVEL0 : level.next();
                if (to == null || level == com.backroomsmod.world.BackroomsLevel.RUN) {
                    player.sendMessage(Text.translatable("company.threshold.charge_fail").formatted(Formatting.GRAY), true);
                    return TypedActionResult.fail(stack);
                }
                if (level == null) Company.startDeployment(player);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
                player.getServer().execute(() -> com.backroomsmod.world.LevelTransitions.arrive(player, to));
            }
            return TypedActionResult.success(stack, world.isClient());
        }
    }

    /** Rank 3 gear: call an extraction. Survive 30 seconds and TRC pulls you out. Single use. */
    public static class ExtractionBeacon extends Item {
        public ExtractionBeacon(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (user instanceof ServerPlayerEntity player && Company.requestExtraction(player)
                    && !player.getAbilities().creativeMode) {
                stack.decrement(1);
            }
            return TypedActionResult.success(stack, world.isClient());
        }
    }

    private CompanyItems() {}
}
