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
 *  - Exit Doors: each level's doors lead to certain other levels (and a few lead out).
 *  - Leaning: crouch against a wall for a few seconds and you may noclip one level deeper
 *    (0 -> 1 -> 2 -> Parking Deep -> Hotel Vacancy -> Poolrooms -> 0).
 *  - Falling: drop through a hole in Level 2's floor and you land in the Poolrooms.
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
        float yaw = level == BackroomsLevel.RUN ? -90f : player.getYaw(); // face down the corridor

        player.stopRiding();
        player.teleport(world, x, y, z, yaw, 0f);
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 50, 0, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0, false, false));
        world.playSound(null, x, y, z, ModSounds.NOCLIP, SoundCategory.AMBIENT, 1.0f, 1.0f);
        player.sendMessage(Text.translatable(messageKey).formatted(Formatting.GRAY, Formatting.ITALIC), true);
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

    /** Where an Exit Door in this level leads; null means out of the Backrooms. */
    @Nullable
    private static BackroomsLevel doorDestination(BackroomsLevel from, Random random) {
        float r = random.nextFloat();
        return switch (from) {
            case LEVEL0 -> pick(r, BackroomsLevel.LEVEL1, .45f, BackroomsLevel.HOTEL, .15f, BackroomsLevel.POOLROOMS, .15f,
                    BackroomsLevel.RUN, .15f, BackroomsLevel.PARKING);
            case LEVEL1 -> pick(r, BackroomsLevel.LEVEL2, .35f, BackroomsLevel.PARKING, .2f, BackroomsLevel.LEVEL0, .2f,
                    BackroomsLevel.RUN, .15f, BackroomsLevel.POOLROOMS);
            case LEVEL2 -> pick(r, BackroomsLevel.LEVEL1, .45f, BackroomsLevel.PARKING, .2f, BackroomsLevel.RUN, .2f,
                    null, 0f, BackroomsLevel.LEVEL0);
            case PARKING -> pick(r, BackroomsLevel.LEVEL1, .4f, BackroomsLevel.HOTEL, .3f, BackroomsLevel.RUN, .2f,
                    null, 0f, null);
            case HOTEL -> pick(r, BackroomsLevel.POOLROOMS, .35f, BackroomsLevel.LEVEL0, .3f, BackroomsLevel.PARKING, .2f,
                    null, 0f, null);
            case POOLROOMS -> pick(r, null, .3f, BackroomsLevel.LEVEL0, .25f, BackroomsLevel.HOTEL, .25f,
                    null, 0f, BackroomsLevel.LEVEL1);
            case RUN -> null;
        };
    }

    /** Weighted pick: a with chance pa, b with pb, c with pc, d with pd, otherwise rest (null = way out). */
    @Nullable
    private static BackroomsLevel pick(float r, @Nullable BackroomsLevel a, float pa, @Nullable BackroomsLevel b, float pb,
                                       @Nullable BackroomsLevel c, float pc, @Nullable BackroomsLevel d, float pd,
                                       @Nullable BackroomsLevel rest) {
        if ((r -= pa) < 0) return a;
        if ((r -= pb) < 0) return b;
        if ((r -= pc) < 0) return c;
        if ((r -= pd) < 0) return d;
        return rest;
    }

    public static void useDoor(ServerPlayerEntity player) {
        BackroomsLevel from = BackroomsLevel.of(player.getWorld());
        if (from == null) { // a door someone placed in the normal world leads in
            send(player, BackroomsLevel.LEVEL0, "message.backrooms.noclip");
            return;
        }
        BackroomsLevel to = doorDestination(from, player.getRandom());
        if (to == null) escape(player);
        else arrive(player, to);
    }

    /** Leaning into a wall long enough takes you one level deeper. */
    @Nullable
    private static BackroomsLevel deeper(BackroomsLevel from) {
        return switch (from) {
            case LEVEL0 -> BackroomsLevel.LEVEL1;
            case LEVEL1 -> BackroomsLevel.LEVEL2;
            case LEVEL2 -> BackroomsLevel.PARKING;
            case PARKING -> BackroomsLevel.HOTEL;
            case HOTEL -> BackroomsLevel.POOLROOMS;
            case POOLROOMS -> BackroomsLevel.LEVEL0;
            case RUN -> null; // no shortcuts out of a chase
        };
    }

    // --- ticking -----------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        boolean second = server.getTicks() % 20 == 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList().toArray(new ServerPlayerEntity[0])) {
            BackroomsLevel level = BackroomsLevel.of(player.getWorld());
            if (level == null || player.isSpectator()) continue;

            // Fell out of the bottom of the level.
            if (player.getY() < -6) {
                BackroomsLevel to = level == BackroomsLevel.LEVEL2 ? BackroomsLevel.POOLROOMS : BackroomsLevel.LEVEL0;
                send(player, to, "message.backrooms.fall." + to.id);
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
        BackroomsLevel target = deeper(level);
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
