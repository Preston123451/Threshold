package com.backroomsmod.entity;

import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.LevelTransitions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Spawns Stalkers in Levels 0-2, out of sight behind players. At most one per player nearby.
 */
public final class StalkerSpawner {
    private static final int CHECK_INTERVAL = 100; // ticks
    private static final float SPAWN_CHANCE = 0.18f; // per check -> roughly every 30s
    private static final int SAFE_TICKS_AFTER_ARRIVAL = 20 * 45;

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(StalkerSpawner::tick);
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % CHECK_INTERVAL != 0) return;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (level != BackroomsLevel.LEVEL0 && level != BackroomsLevel.LEVEL1 && level != BackroomsLevel.LEVEL2) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            if (LevelTransitions.ticksSinceArrival(player) < SAFE_TICKS_AFTER_ARRIVAL) continue;
            Box area = player.getBoundingBox().expand(80, 16, 80);
            if (!world.getEntitiesByClass(StalkerEntity.class, area, e -> true).isEmpty()) continue;
            if (world.random.nextFloat() > SPAWN_CHANCE) continue;
            trySpawnBehind(world, player, level);
        }
    }

    private static void trySpawnBehind(ServerWorld world, ServerPlayerEntity player, BackroomsLevel level) {
        Vec3d look = player.getRotationVec(1f);
        for (int attempt = 0; attempt < 30; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2;
            double dist = 16 + world.random.nextDouble() * 16;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            Vec3d dir = new Vec3d(x - player.getX(), 0, z - player.getZ()).normalize();
            if (dir.dotProduct(new Vec3d(look.x, 0, look.z).normalize()) > -0.2) continue; // must be behind
            if (!level.isWalkable(x, z)) continue;
            StalkerEntity stalker = ModEntities.STALKER.create(world);
            if (stalker == null) return;
            stalker.refreshPositionAndAngles(x + 0.5, level.spawnY, z + 0.5, world.random.nextFloat() * 360f, 0f);
            stalker.initialize(world, world.getLocalDifficulty(stalker.getBlockPos()), SpawnReason.EVENT, null);
            world.spawnEntity(stalker);
            return;
        }
    }

    private StalkerSpawner() {}
}
