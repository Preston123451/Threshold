package com.backroomsmod.world;

import com.backroomsmod.ModSounds;
import com.backroomsmod.block.ModBlocks;
import com.backroomsmod.entity.ModEntities;
import com.backroomsmod.sanity.Sanity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Anomalies: things that just... happen. Unannounced, unpredictable, once every few minutes:
 * a knock on the wall beside you, the room quietly rearranging itself around you, lost time,
 * a gift that wasn't there a moment ago, someone who looks like you standing where you were.
 */
public final class Anomalies {
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(Anomalies::tick);
    }

    private static void tick(ServerWorld world) {
        if (world.getTime() % 400 != 200) return;
        BackroomsLevel level = BackroomsLevel.of(world);
        if (level == null || level == BackroomsLevel.END || level == BackroomsLevel.RUN) return;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;
            if (LevelTransitions.ticksSinceArrival(player) < 20 * 60) continue;
            if (world.random.nextFloat() > 0.07f * ThresholdRules.spawnRate(world)) continue;
            fire(world, player, level, world.random.nextInt(6));
        }
    }

    public static void fire(ServerWorld world, ServerPlayerEntity player, BackroomsLevel level, int which) {
        Vec3d behind = player.getPos().subtract(player.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(14));
        switch (which) {
            case 0 -> { // knocking, from the wall right beside you
                Direction side = player.getHorizontalFacing().rotateYClockwise();
                BlockPos at = player.getBlockPos().offset(side, 2);
                for (int i = 0; i < 3; i++) {
                    world.playSound(null, at, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.AMBIENT, 1.6f, 0.6f + i * 0.02f);
                }
                say(player, "anomaly.threshold.knock");
            }
            case 1 -> { // the room rearranges: you're somewhere else in the same level
                BlockPos to = level.findSpawn(player.getRandom());
                player.teleport(world, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, player.getYaw(), player.getPitch());
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 30, 0, false, false));
                say(player, "anomaly.threshold.moved");
            }
            case 2 -> { // lost time
                Sanity.add(player, -15f);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 160, 0, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 200, 1, false, false));
                say(player, "anomaly.threshold.lost_time");
            }
            case 3 -> { // a gift: a crate behind you that wasn't there before
                BlockPos at = BlockPos.ofFloored(player.getPos().subtract(player.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(2)));
                if (world.getBlockState(at).isAir() && !world.getBlockState(at.down()).isAir()) {
                    world.setBlockState(at, ModBlocks.SUPPLY_CRATE.getDefaultState(), 3);
                    if (world.getBlockEntity(at) instanceof net.minecraft.inventory.LootableInventory inv) {
                        inv.setLootTable(Level0ChunkGenerator.SUPPLY_LOOT, world.random.nextLong());
                    }
                    say(player, "anomaly.threshold.gift");
                }
            }
            case 4 -> { // you, standing where you just were
                spawn(world, ModEntities.PLAYER_MIMIC, behind);
                say(player, "anomaly.threshold.double");
            }
            default -> { // a figure at the end of the hall
                spawn(world, ModEntities.LURKER, player.getPos().add(player.getRotationVec(1f).multiply(1, 0, 1).normalize().multiply(24)));
                world.playSound(null, player.getBlockPos(), ModSounds.WHISPER, SoundCategory.AMBIENT, 1f, 0.7f);
            }
        }
    }

    private static void spawn(ServerWorld world, net.minecraft.entity.EntityType<? extends MobEntity> type, Vec3d at) {
        MobEntity mob = type.create(world);
        if (mob == null) return;
        BlockPos pos = BlockPos.ofFloored(at);
        if (!world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) return;
        mob.refreshPositionAndAngles(at.x, pos.getY(), at.z, 0f, 0f);
        mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
        world.spawnEntity(mob);
    }

    private static void say(ServerPlayerEntity player, String key) {
        player.sendMessage(Text.translatable(key).formatted(Formatting.GRAY, Formatting.ITALIC), true);
    }

    private Anomalies() {}
}
