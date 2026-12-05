package com.backroomsmod.entity;

import com.backroomsmod.item.FlashlightItem;
import com.backroomsmod.world.BackroomsLevel;
import com.backroomsmod.world.LevelTransitions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Spawns the Backrooms' inhabitants around players, per level. At most one of each kind
 * near a player at a time; hostile ones wait until you've been in a level for 45 seconds.
 */
public final class BackroomsSpawner {
    private static final int CHECK_INTERVAL = 100;
    private static final int SAFE_TICKS_AFTER_ARRIVAL = 20 * 45;

    private enum Where { BEHIND, ANYWHERE, DARK, CEILING, WATER }

    private record Rule(EntityType<? extends MobEntity> type, Set<BackroomsLevel> levels, float chance,
                        Where where, double minDist, double maxDist, boolean hostile, float heightOffset) {}

    private static final BackroomsLevel L0 = BackroomsLevel.LEVEL0, L1 = BackroomsLevel.LEVEL1, L2 = BackroomsLevel.LEVEL2,
            POOL = BackroomsLevel.POOLROOMS, PARK = BackroomsLevel.PARKING, HOTEL = BackroomsLevel.HOTEL,
            MALL = BackroomsLevel.MALL, SCHOOL = BackroomsLevel.SCHOOL, OFFICE = BackroomsLevel.OFFICE,
            FACILITY = BackroomsLevel.FACILITY, DRAINED = BackroomsLevel.DRAINED,
            SUBWAY = BackroomsLevel.SUBWAY, GREEN = BackroomsLevel.GREENHOUSE;

    private static List<Rule> rules() {
        return List.of(
                new Rule(ModEntities.SWIMMER, EnumSet.of(POOL, SUBWAY), 0.12f, Where.WATER, 8, 24, true, 0),
                new Rule(ModEntities.BELLHOP, EnumSet.of(HOTEL), 0.08f, Where.ANYWHERE, 16, 28, true, 0),
                new Rule(ModEntities.LIVING_MANNEQUIN, EnumSet.of(MALL, OFFICE), 0.10f, Where.BEHIND, 14, 26, true, 0),
                new Rule(ModEntities.STALKER, EnumSet.of(L0, L1, L2, PARK, HOTEL, MALL, SCHOOL, OFFICE, FACILITY, SUBWAY), 0.15f, Where.BEHIND, 16, 32, true, 0),
                new Rule(ModEntities.SMILER, EnumSet.of(L0, L1, L2, PARK, HOTEL, MALL, SCHOOL, OFFICE, DRAINED), 0.35f, Where.DARK, 12, 22, true, 1.2f),
                new Rule(ModEntities.HOUND, EnumSet.of(L1, L2, PARK, SCHOOL, SUBWAY), 0.10f, Where.ANYWHERE, 20, 36, true, 0),
                new Rule(ModEntities.LURKER, EnumSet.of(L0, L1, L2, PARK, HOTEL, MALL, SCHOOL, OFFICE, FACILITY, DRAINED), 0.06f, Where.BEHIND, 20, 30, true, 0),
                new Rule(ModEntities.PARTY_GUEST, EnumSet.of(L0, HOTEL, MALL), 0.06f, Where.ANYWHERE, 16, 28, true, 0),
                new Rule(ModEntities.WANDERER, EnumSet.of(POOL, HOTEL, L1), 0.06f, Where.ANYWHERE, 12, 24, false, 0),
                new Rule(ModEntities.PLAYER_MIMIC, EnumSet.of(L0, L1, PARK, HOTEL, MALL, SCHOOL, OFFICE, FACILITY), 0.05f, Where.ANYWHERE, 20, 30, true, 0),
                new Rule(ModEntities.CEILING_WATCHER, EnumSet.of(L0, HOTEL, MALL, SCHOOL, OFFICE), 0.06f, Where.CEILING, 10, 24, true, 0),
                new Rule(ModEntities.CARPET_CRAWLER, EnumSet.of(L0, HOTEL, OFFICE), 0.07f, Where.ANYWHERE, 12, 24, true, 0),
                new Rule(ModEntities.FLICKER, EnumSet.of(L0, L1, HOTEL, OFFICE, SCHOOL, FACILITY), 0.04f, Where.CEILING, 10, 24, true, 0),
                new Rule(ModEntities.CAMERA_MAN, EnumSet.of(L0, L1, PARK, MALL, SCHOOL, OFFICE, FACILITY, DRAINED, GREEN), 0.04f, Where.BEHIND, 18, 28, true, 0),
                new Rule(ModEntities.FACELING, EnumSet.of(L1, PARK, MALL, SCHOOL, FACILITY, GREEN), 0.08f, Where.ANYWHERE, 14, 28, true, 0),
                new Rule(ModEntities.WANDERER_MIMIC, EnumSet.of(POOL, HOTEL, L1), 0.03f, Where.ANYWHERE, 12, 24, true, 0));
    }

    private static List<Rule> RULES;

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(BackroomsSpawner::tick);
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % CHECK_INTERVAL != 0) return;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (level == null || level == BackroomsLevel.RUN || level == BackroomsLevel.END) return;
        if (RULES == null) RULES = rules();
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            boolean settled = LevelTransitions.ticksSinceArrival(player) >= SAFE_TICKS_AFTER_ARRIVAL;
            for (Rule rule : RULES) {
                if (!rule.levels.contains(level) || (rule.hostile && !settled)) continue;
                if (world.random.nextFloat() > rule.chance * com.backroomsmod.world.ThresholdRules.spawnRate(world)) continue;
                if (rule.where == Where.DARK && !inDark(world, player)) continue;
                if (!world.getEntitiesByType(rule.type, player.getBoundingBox().expand(64, 16, 64), e -> true).isEmpty()) continue;
                trySpawn(world, player, level, rule);
            }
        }
    }

    private static boolean inDark(ServerWorld world, ServerPlayerEntity player) {
        return world.getLightLevel(LightType.BLOCK, BlockPos.ofFloored(player.getEyePos())) < 6
                && FlashlightItem.litStack(player).isEmpty();
    }

    private static void trySpawn(ServerWorld world, ServerPlayerEntity player, BackroomsLevel level, Rule rule) {
        Vec3d look = player.getRotationVec(1f);
        Vec3d flatLook = new Vec3d(look.x, 0, look.z).normalize();
        for (int attempt = 0; attempt < 30; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2;
            double dist = rule.minDist + world.random.nextDouble() * (rule.maxDist - rule.minDist);
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
            if (rule.where == Where.BEHIND) {
                Vec3d dir = new Vec3d(x - player.getX(), 0, z - player.getZ()).normalize();
                if (dir.dotProduct(flatLook) > -0.2) continue;
            }
            BlockPos pos = new BlockPos(x, level.spawnY, z);
            if (rule.where == Where.WATER) { // in the water, below the surface
                BlockPos.Mutable w = new BlockPos.Mutable(x, level.spawnY + 1, z);
                while (w.getY() > 1 && !world.getBlockState(w).isOf(net.minecraft.block.Blocks.WATER)) w.move(0, -1, 0);
                if (!world.getBlockState(w).isOf(net.minecraft.block.Blocks.WATER)) continue;
                pos = w.toImmutable();
            } else if (!level.isWalkable(x, z)) continue;
            if (rule.where == Where.DARK && world.getLightLevel(LightType.BLOCK, pos.up()) >= 4) continue;
            MobEntity mob = rule.type.create(world);
            if (mob == null) return;
            double y = rule.where == Where.WATER ? pos.getY() : level.spawnY + rule.heightOffset;
            if (rule.where == Where.CEILING) { // hang from the first ceiling above the floor
                BlockPos.Mutable up = pos.mutableCopy();
                while (up.getY() < level.spawnY + 12 && world.getBlockState(up).isAir()) up.move(0, 1, 0);
                if (world.getBlockState(up).isAir()) continue;
                y = up.getY() - mob.getHeight();
            }
            mob.refreshPositionAndAngles(x + 0.5, y, z + 0.5, world.random.nextFloat() * 360f, 0f);
            mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
            world.spawnEntity(mob);
            if (rule.type == ModEntities.HOUND) { // hounds hunt in packs
                for (int i = 0, extra = 1 + world.random.nextInt(2); i < extra; i++) {
                    MobEntity packmate = rule.type.create(world);
                    if (packmate == null || !level.isWalkable(x + i + 1, z)) continue;
                    packmate.refreshPositionAndAngles(x + i + 1.5, y, z + 0.5, world.random.nextFloat() * 360f, 0f);
                    world.spawnEntity(packmate);
                }
            }
            return;
        }
    }

    private BackroomsSpawner() {}
}
