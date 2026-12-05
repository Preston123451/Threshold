package com.backroomsmod.world;

import com.backroomsmod.ModSounds;
import com.backroomsmod.company.Company;
import com.backroomsmod.entity.HollowEntity;
import com.backroomsmod.entity.ModEntities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Moving between levels:
 * Levels go in order: 0 Yellow Rooms -> 1 Warehouse -> 2 Pipe Tunnels -> 3 Parking Deep ->
 * 4 Hotel Vacancy -> 5 Poolrooms -> ! Run -> out. Every way down takes you to the next one:
 *  - Exit Doors.
 *  - Leaning: crouch against a wall for a few seconds.
 *  - Falling: drop through a hole in the floor (Level 2 has them).
 *  - Level !: a few seconds after you arrive, something starts chasing you. The far door is an exit.
 */
public final class LevelTransitions {
    private static final Map<UUID, Long> ARRIVAL_TIME = new HashMap<>();
    private static final Map<UUID, Integer> LEAN_SECONDS = new HashMap<>();
    private static final Map<UUID, Long> PENDING_CHASE = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(LevelTransitions::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUuid();
            LEAN_SECONDS.remove(id);
            PENDING_CHASE.remove(id);
        });
    }

    // --- travelling --------------------------------------------------------------------------

    public static void send(ServerPlayerEntity player, BackroomsLevel level, String messageKey) {
        ServerWorld world = player.getServer().getWorld(level.key);
        if (world == null) return;
        BlockPos spawn = level.findSpawn(player.getRandom());
        double x = spawn.getX() + 0.5, y = spawn.getY(), z = spawn.getZ() + 0.5;
        float yaw = level == BackroomsLevel.RUN || level == BackroomsLevel.END ? -90f : player.getYaw(); // face the way forward

        player.stopRiding();
        player.teleport(world, x, y, z, yaw, 0f);
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 50, 0, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0, false, false));
        world.playSound(null, x, y, z, ModSounds.NOCLIP, SoundCategory.AMBIENT, 1.0f, 1.0f);
        player.sendMessage(Text.translatable(messageKey).formatted(Formatting.GRAY, Formatting.ITALIC), true);
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 50, 20));
        player.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("level.backrooms." + level.id)
                .formatted(Formatting.GRAY)));
        player.networkHandler.sendPacket(new TitleS2CPacket(level == BackroomsLevel.END
                ? Text.translatable("level.threshold.end_title").formatted(Formatting.GOLD)
                : Text.translatable("level.backrooms.title", level.number())
                        .formatted(level == BackroomsLevel.RUN ? Formatting.DARK_RED : Formatting.YELLOW)));
        if (level == BackroomsLevel.END) player.removeStatusEffect(StatusEffects.NAUSEA);
        ARRIVAL_TIME.put(player.getUuid(), world.getTime());
        LEAN_SECONDS.remove(player.getUuid());
        Company.record(player, "level:" + level.id);
        if (level == BackroomsLevel.RUN) {
            PENDING_CHASE.put(player.getUuid(), world.getTime() + 70);
        }
    }

    public static void arrive(ServerPlayerEntity player, BackroomsLevel level) {
        send(player, level, "message.backrooms.arrive." + level.id);
    }

    /** Out of the Backrooms, back to the overworld spawn. */
    public static void escape(ServerPlayerEntity player) {
        ServerWorld overworld = player.getServer().getOverworld();
        BlockPos top = overworld.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, overworld.getSpawnPos());
        player.stopRiding();
        player.teleport(overworld, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, player.getYaw(), player.getPitch());
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 40, 0, false, false));
        overworld.playSound(null, top, ModSounds.NOCLIP, SoundCategory.AMBIENT, 1.0f, 1.4f);
        player.sendMessage(Text.translatable("message.backrooms.escaped").formatted(Formatting.GREEN, Formatting.ITALIC), true);
        ARRIVAL_TIME.remove(player.getUuid());
        PENDING_CHASE.remove(player.getUuid());
        Company.debrief(player);
    }

    public static void useDoor(ServerPlayerEntity player) {
        BackroomsLevel from = BackroomsLevel.of(player.getWorld());
        if (from == null) { // a door someone placed in the normal world leads in
            send(player, BackroomsLevel.LEVEL0, "message.backrooms.noclip");
            return;
        }
        BackroomsLevel to = from.next();
        if (to == null) {
            escape(player); // the last door
            return;
        }
        // Unpredictable: now and then a door doesn't lead where it should.
        if (from != BackroomsLevel.RUN && player.getRandom().nextFloat() < 0.07f) {
            BackroomsLevel[] all = BackroomsLevel.values();
            BackroomsLevel wrong;
            do wrong = all[player.getRandom().nextInt(all.length)];
            while (wrong == from || wrong == BackroomsLevel.END || wrong == BackroomsLevel.RUN || wrong == BackroomsLevel.DRAINED);
            send(player, wrong, "message.threshold.wrong_door");
            return;
        }
        arrive(player, to);
    }

    // --- ticking -----------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        boolean second = server.getTicks() % 20 == 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList().toArray(new ServerPlayerEntity[0])) {
            BackroomsLevel level = BackroomsLevel.of(player.getWorld());
            if (level == null || player.isSpectator()) continue;

            // Fell out of the bottom of the level.
            if (player.getY() < -6) {
                BackroomsLevel to = level == BackroomsLevel.POOLROOMS ? BackroomsLevel.DRAINED // down the drain...
                        : level.next() != null ? level.next() : BackroomsLevel.LEVEL0;
                send(player, to, to == BackroomsLevel.DRAINED ? "message.threshold.drain" : "message.backrooms.fall");
                continue;
            }

            Long chaseAt = PENDING_CHASE.get(player.getUuid());
            if (chaseAt != null && player.getServerWorld().getTime() >= chaseAt) {
                PENDING_CHASE.remove(player.getUuid());
                if (level == BackroomsLevel.RUN) startChase(player);
            }

            if (second) tickLean(player, level);
        }
    }

    private static void tickLean(ServerPlayerEntity player, BackroomsLevel level) {
        BackroomsLevel target = level == BackroomsLevel.RUN ? null : level.next(); // no shortcuts out of a chase
        if (target == null || !player.isSneaking() || !againstWall(player)) {
            LEAN_SECONDS.remove(player.getUuid());
            return;
        }
        int seconds = LEAN_SECONDS.merge(player.getUuid(), 1, Integer::sum);
        if (seconds >= 4 && player.getRandom().nextFloat() < 0.25f) {
            send(player, target, "message.backrooms.lean." + target.id);
        }
    }

    private static boolean againstWall(ServerPlayerEntity player) {
        Direction facing = player.getHorizontalFacing();
        BlockPos front = BlockPos.ofFloored(player.getX() + facing.getOffsetX() * 0.4, player.getY() + 0.5,
                player.getZ() + facing.getOffsetZ() * 0.4);
        return player.getWorld().getBlockState(front).isSolidBlock(player.getWorld(), front);
    }

    private static void startChase(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        HollowEntity hollow = ModEntities.HOLLOW.create(world);
        if (hollow == null) return;
        double x = Math.max(-14, player.getX() - 16);
        hollow.refreshPositionAndAngles(x, RunChunkGenerator.FLOOR_Y + 1, 0.5, -90f, 0f);
        hollow.initialize(world, world.getLocalDifficulty(hollow.getBlockPos()), SpawnReason.EVENT, null);
        world.spawnEntity(hollow);
        world.playSound(null, hollow.getBlockPos(), ModSounds.STALKER_ATTACK, SoundCategory.HOSTILE, 2.0f, 0.5f);
        player.sendMessage(Text.translatable("message.backrooms.run").formatted(Formatting.DARK_RED, Formatting.BOLD), true);
    }

    /** How long the player has been in their current level (a large number if we don't know). */
    public static long ticksSinceArrival(ServerPlayerEntity player) {
        Long t = ARRIVAL_TIME.get(player.getUuid());
        return t == null ? Long.MAX_VALUE : player.getServerWorld().getTime() - t;
    }

    private LevelTransitions() {}
}
