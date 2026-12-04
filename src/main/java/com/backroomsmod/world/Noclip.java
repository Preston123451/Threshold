package com.backroomsmod.world;

import com.backroomsmod.sanity.Sanity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;

/** Getting in: suffocating in a wall in the normal world can noclip you into Level 0. */
public final class Noclip {
    /** Chance per suffocation hit to fall into the Backrooms instead of taking damage. */
    public static final float CHANCE = 0.2f;

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player
                    && source.isOf(DamageTypes.IN_WALL)
                    && !ModWorldgen.isBackrooms(player.getWorld())
                    && player.getRandom().nextFloat() < CHANCE) {
                sendToLevel0(player);
                return false;
            }
            return true;
        });

        // Dying in the Backrooms doesn't get you out: you wake up somewhere else in Level 0.
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive && ModWorldgen.isBackrooms(oldPlayer.getWorld())) {
                LevelTransitions.send(newPlayer, BackroomsLevel.LEVEL0, "message.backrooms.respawn");
                Sanity.set(newPlayer, 70f);
            }
        });

        // Dev runs only (set by the Gradle runClient task): start inside Level 0 for quick testing.
        if (Boolean.getBoolean("backrooms.dev.startInside")) {
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
                ServerPlayerEntity player = handler.getPlayer();
                if (!ModWorldgen.isBackrooms(player.getWorld())) {
                    server.execute(() -> sendToLevel0(player));
                }
            });
        }
    }

    public static void sendToLevel0(ServerPlayerEntity player) {
        LevelTransitions.send(player, BackroomsLevel.LEVEL0, "message.backrooms.noclip");
    }

    private Noclip() {}
}
