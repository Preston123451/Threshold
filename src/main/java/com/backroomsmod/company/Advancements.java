package com.backroomsmod.company;

import com.backroomsmod.BackroomsMod;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.server.network.ServerPlayerEntity;

/** Grants THRESHOLD advancements that can't be detected by vanilla triggers (they use "impossible"). */
public final class Advancements {
    public static void grant(ServerPlayerEntity player, String name) {
        AdvancementEntry entry = player.getServer().getAdvancementLoader().get(BackroomsMod.id(name));
        if (entry != null) player.getAdvancementTracker().grantCriterion(entry, "trigger");
    }

    private Advancements() {}
}
