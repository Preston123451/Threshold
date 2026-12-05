package com.backroomsmod.company;

import com.backroomsmod.BackroomsMod;
import com.backroomsmod.ModSounds;
import com.backroomsmod.item.ModItems;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;

/**
 * TRC employee ranks. You earn XP from every extraction (more for completed contracts);
 * each promotion unlocks more stock at the Supply Terminal and harder, better-paid contracts.
 */
public final class Ranks {
    public static final AttachmentType<Integer> XP = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).copyOnDeath().initializer(() -> 0).buildAndRegister(BackroomsMod.id("trc_xp"));
    /** Successful extractions — also makes the nightmares worse. */
    public static final AttachmentType<Integer> ESCAPES = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT).copyOnDeath().initializer(() -> 0).buildAndRegister(BackroomsMod.id("trc_escapes"));

    /** XP needed for each rank: Trainee, Field Tech, Recovery Specialist, Senior Specialist, Site Lead. */
    private static final int[] THRESHOLDS = {0, 6, 16, 32, 55};
    public static final int MAX = THRESHOLDS.length - 1;

    public static int rank(ServerPlayerEntity player) {
        return rankFor(player.getAttachedOrCreate(XP));
    }

    public static int rankFor(int xp) {
        int r = 0;
        for (int i = 0; i < THRESHOLDS.length; i++) if (xp >= THRESHOLDS[i]) r = i;
        return r;
    }

    /** XP still needed for the next rank, or -1 at max rank. */
    public static int xpToNext(int xp) {
        int r = rankFor(xp);
        return r >= MAX ? -1 : THRESHOLDS[r + 1] - xp;
    }

    public static String titleKey(int rank) {
        return "rank.threshold." + rank;
    }

    /** Adds XP and announces any promotion. */
    public static void addXp(ServerPlayerEntity player, int amount) {
        int before = player.getAttachedOrCreate(XP);
        int after = before + amount;
        player.setAttached(XP, after);
        int oldRank = rankFor(before), newRank = rankFor(after);
        if (newRank > oldRank) {
            player.sendMessage(Text.translatable("company.threshold.promoted",
                    Text.translatable(titleKey(newRank)).formatted(Formatting.YELLOW)).formatted(Formatting.GOLD), false);
            player.sendMessage(Text.translatable("company.threshold.unlocks." + newRank).formatted(Formatting.GRAY), false);
            for (int r = 1; r <= newRank; r++) Advancements.grant(player, "rank_" + r);
            player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundCategory.PLAYERS, 0.8f, 1.0f);
        }
    }

    /** Supply Terminal stock for a rank. */
    public static TradeOfferList offers(int rank) {
        TradeOfferList list = new TradeOfferList();
        list.add(offer(1, new ItemStack(ModItems.ALMOND_WATER, 2)));
        list.add(offer(1, new ItemStack(ModItems.BATTERY, 2)));
        list.add(offer(4, new ItemStack(ModItems.FLASHLIGHT)));
        list.add(offer(3, new ItemStack(ModItems.CALM_PILLS, 2)));
        list.add(offer(2, new ItemStack(Items.COOKED_BEEF, 6)));
        list.add(offer(2, new ItemStack(ModItems.WALKIE_TALKIE)));
        if (rank >= 1) {
            list.add(offer(5, new ItemStack(ModItems.DREAMCATCHER)));
            list.add(offer(8, new ItemStack(ModItems.PRO_FLASHLIGHT)));
            list.add(offer(6, new ItemStack(Items.IRON_SWORD)));
            list.add(offer(5, new ItemStack(ModItems.TRC_LOCATOR)));
        }
        if (rank >= 2) {
            list.add(offer(6, new ItemStack(ModItems.NOCLIP_CHARGE)));
            list.add(offer(6, new ItemStack(Items.SHIELD)));
        }
        if (rank >= 3) {
            list.add(offer(14, new ItemStack(ModItems.EXTRACTION_BEACON)));
            list.add(offer(10, new ItemStack(Items.IRON_CHESTPLATE)));
        }
        if (rank >= 4) {
            list.add(offer(6, new ItemStack(ModItems.GOLDEN_ALMOND_WATER)));
            list.add(offer(20, new ItemStack(Items.DIAMOND_SWORD)));
        }
        return list;
    }

    private static TradeOffer offer(int chits, ItemStack sell) {
        return new TradeOffer(new TradedItem(ModItems.PAY_CHIT, chits), sell, 99999, 0, 0f);
    }

    private Ranks() {}
}
