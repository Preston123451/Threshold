package com.backroomsmod.world;

import com.backroomsmod.ModSounds;
import com.backroomsmod.sanity.Sanity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Getting in (suffocating in a wall can noclip you out of reality) and getting out. */
public final class Noclip {
    /** Chance per suffocation hit to fall into the Backrooms instead of taking damage. */
    public static final float CHANCE = 0.2f;
    private static final Map<UUID, Long> ARRIVAL_TIME = new HashMap<>();

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player
                    && source.isOf(DamageTypes.IN_WALL)
                    && !player.getWorld().getRegistryKey().equals(ModWorldgen.LEVEL0)
                    && player.getRandom().nextFloat() < CHANCE) {
                sendToLevel0(player);
                return false;
            }
            return true;
        });

        // Dying in the Backrooms doesn't get you out: you wake up somewhere else in Level 0.
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (!alive && ModWorldgen.isBackrooms(oldPlayer.getWorld())) {
                sendToLevel0(newPlayer, "message.backrooms.respawn");
                Sanity.set(newPlayer, 70f);
            }
        });

        // Dev runs only (set by the Gradle runClient task): start inside Level 0 for quick testing.
        if (Boolean.getBoolean("backrooms.dev.startInside")) {
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
                ServerPlayerEntity player = handler.getPlayer();
                if (!player.getWorld().getRegistryKey().equals(ModWorldgen.LEVEL0)) {
                    server.execute(() -> sendToLevel0(player));
                }
            });
        }
    }

    public static void sendToLevel0(ServerPlayerEntity player) {
        sendToLevel0(player, "message.backrooms.noclip");
    }

    public static void sendToLevel0(ServerPlayerEntity player, String messageKey) {
        ServerWorld level0 = player.getServer().getWorld(ModWorldgen.LEVEL0);
        if (level0 == null) return;
        Random random = player.getRandom();
        // Land in the middle of a random cell far from the origin; cell interiors are always open.
        int cx = random.nextInt(20000) - 10000;
        int cz = random.nextInt(20000) - 10000;
        double x = cx * Level0Layout.CELL + 2.5;
        double z = cz * Level0Layout.CELL + 5.5;
        double y = Level0Layout.FLOOR_Y + 1;

        player.teleport(level0, x, y, z, player.getYaw(), 0f);
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 50, 0, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0, false, false));
        level0.playSound(null, x, y, z, ModSounds.NOCLIP, SoundCategory.AMBIENT, 1.0f, 1.0f);
        player.sendMessage(Text.translatable(messageKey).formatted(Formatting.GRAY, Formatting.ITALIC), true);
        ARRIVAL_TIME.put(player.getUuid(), level0.getTime());
    }

    public static void sendHome(ServerPlayerEntity player) {
        ServerWorld overworld = player.getServer().getOverworld();
        BlockPos top = overworld.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, overworld.getSpawnPos());
        player.teleport(overworld, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, player.getYaw(), player.getPitch());
        ARRIVAL_TIME.remove(player.getUuid());
    }

    /** How long the player has been in Level 0 (a large number if we don't know). */
    public static long ticksSinceArrival(ServerPlayerEntity player) {
        Long t = ARRIVAL_TIME.get(player.getUuid());
        return t == null ? Long.MAX_VALUE : player.getServerWorld().getTime() - t;
    }

    private Noclip() {}
}
