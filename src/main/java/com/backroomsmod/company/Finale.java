package com.backroomsmod.company;

import com.backroomsmod.item.ModItems;
import com.backroomsmod.world.LevelTransitions;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Walking through the Door at the end of THE THRESHOLD: the real way out. A big title, a bonus,
 * the haunting lifts, and you wake up home.
 */
public final class Finale {
    private static final Map<UUID, Long> DONE = new HashMap<>();

    public static void complete(ServerPlayerEntity player) {
        long now = player.getServerWorld().getTime();
        Long last = DONE.get(player.getUuid());
        if (last != null && now - last < 200) return;
        DONE.put(player.getUuid(), now);

        Company.record(player, "level:the_threshold");
        Advancements.grant(player, "the_threshold");
        Ranks.addXp(player, 10);
        ItemStack bonus = new ItemStack(ModItems.PAY_CHIT, 15);
        if (!player.getInventory().insertStack(bonus)) player.dropItem(bonus, false);
        boolean wasHaunted = player.getAttachedOrCreate(Company.HAUNTED);

        player.getServer().execute(() -> {
            LevelTransitions.escape(player);
            if (wasHaunted) {
                player.setAttached(Company.HAUNTED, false);
                player.sendMessage(Text.translatable("finale.threshold.unhaunted").formatted(Formatting.AQUA, Formatting.ITALIC), false);
            }
            player.networkHandler.sendPacket(new TitleFadeS2CPacket(20, 100, 40));
            player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("finale.threshold.subtitle").formatted(Formatting.GRAY)));
            player.networkHandler.sendPacket(new TitleS2CPacket(Text.translatable("finale.threshold.title").formatted(Formatting.GOLD, Formatting.BOLD)));
            player.getServerWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1f, 0.8f);
            for (int i = 0; i < 5; i++) {
                player.sendMessage(Text.translatable("finale.threshold.credits." + i).formatted(i == 0 ? Formatting.GOLD : Formatting.GRAY), false);
            }
        });
    }

    private Finale() {}
}
